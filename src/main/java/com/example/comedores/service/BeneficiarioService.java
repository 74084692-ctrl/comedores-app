package com.example.comedores.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.comedores.config.Tiempo;
import com.example.comedores.dto.BeneficiarioActualizarRequest;
import com.example.comedores.dto.BeneficiarioDTO;
import com.example.comedores.dto.BeneficiarioRequest;
import com.example.comedores.dto.Pagina;
import com.example.comedores.exception.RecursoNoEncontradoException;
import com.example.comedores.exception.ReglaNegocioException;
import com.example.comedores.mapper.Mapeador;
import com.example.comedores.model.Beneficiario;
import com.example.comedores.model.Comedor;
import com.example.comedores.repository.BeneficiarioRepository;
import com.example.comedores.repository.ComedorRepository;
import com.example.comedores.repository.RacionRepository;
import com.example.comedores.seguridad.ContextoSeguridad;
import com.example.comedores.seguridad.ServicioCifrado;

@Service
public class BeneficiarioService {

    private static final Logger log = LoggerFactory.getLogger(BeneficiarioService.class);
    private static final int TAMANO_MAXIMO = 100;

    private final BeneficiarioRepository beneficiarioRepository;
    private final ComedorRepository comedorRepository;
    private final RacionRepository racionRepository;
    private final ServicioCifrado cifrado;
    private final ContextoSeguridad contexto;
    private final AuditoriaService auditoria;

    public BeneficiarioService(BeneficiarioRepository beneficiarioRepository, ComedorRepository comedorRepository,
                                   RacionRepository racionRepository, ServicioCifrado cifrado,
                                   ContextoSeguridad contexto, AuditoriaService auditoria) {
        this.beneficiarioRepository = beneficiarioRepository;
        this.comedorRepository = comedorRepository;
        this.racionRepository = racionRepository;
        this.cifrado = cifrado;
        this.contexto = contexto;
        this.auditoria = auditoria;
    }

    // READ: listado paginado con busqueda por nombre, limitado al comedor del usuario
    @Transactional(readOnly = true)
    public Pagina<BeneficiarioDTO> listar(Long comedorId, String texto, int pagina, int tamano) {
        Long alcance = contexto.comedorParaLeer(comedorId);
        String filtro = (texto == null || texto.isBlank()) ? null : texto.trim();
        int tam = Math.min(Math.max(tamano, 1), TAMANO_MAXIMO);

        Page<Beneficiario> p = beneficiarioRepository.buscar(alcance, filtro, PageRequest.of(Math.max(pagina, 0), tam));
        List<BeneficiarioDTO> contenido = p.getContent().stream().map(this::aDTO).toList();
        return new Pagina<>(contenido, p.getNumber(), p.getSize(), p.getTotalElements());
    }
    @Transactional(readOnly = true)
    public BeneficiarioDTO buscarPorId(Long id) {
        Beneficiario b = obtener(id);
        contexto.verificarAcceso(b.getComedor().getId());
        return aDTO(b);
    }

    // CREATE
    @Transactional
    public BeneficiarioDTO crear(BeneficiarioRequest request) {
        Long comedorId = contexto.comedorParaEscribir(request.comedorId());
        Comedor comedor = comedorRepository.findById(comedorId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el comedor con id " + comedorId));
        if (!comedor.isActivo()) {
            throw new ReglaNegocioException("El comedor esta desactivado");
        }

        String dni = request.dni().trim();
        String huella = cifrado.huella(dni);
        if (beneficiarioRepository.existsByComedorIdAndDniHash(comedorId, huella)) {
            throw new ReglaNegocioException("Ya existe un beneficiario con ese DNI en este comedor");
        }

        Beneficiario b = new Beneficiario();
        b.setComedor(comedor);
        b.setNombreCompleto(request.nombreCompleto().trim());
        b.setDniCifrado(cifrado.cifrar(dni));
        b.setDniHash(huella);
        b.setCategoria(request.categoria());
        b.setConsentimiento(true);
        b.setFechaConsentimiento(Tiempo.hoy());
        beneficiarioRepository.save(b);

        // Por privacidad, la bitacora NO guarda el DNI ni el nombre: solo identificadores
        auditoria.registrar("BENEFICIARIO_CREADO", "Beneficiario", b.getId(), "comedor=" + comedorId);
        return aDTO(b);
    }

    // UPDATE (el DNI no se modifica)
    @Transactional
    public BeneficiarioDTO actualizar(Long id, BeneficiarioActualizarRequest request) {
        Beneficiario b = obtener(id);
        contexto.comedorParaEscribir(b.getComedor().getId());

        b.setNombreCompleto(request.nombreCompleto().trim());
        b.setCategoria(request.categoria());
        b.setActivo(request.activo());
        beneficiarioRepository.save(b);
        auditoria.registrar("BENEFICIARIO_MODIFICADO", "Beneficiario", b.getId(), "activo=" + b.isActivo());
        return aDTO(b);
    }

    // DELETE
    @Transactional
    public void eliminar(Long id) {
        Beneficiario b = obtener(id);
        contexto.comedorParaEscribir(b.getComedor().getId());

        if (racionRepository.existsByBeneficiarioId(id)) {
            throw new ReglaNegocioException("No se puede eliminar: ya recibio raciones. Desactivalo en su lugar");
        }
        beneficiarioRepository.delete(b);
        auditoria.registrar("BENEFICIARIO_ELIMINADO", "Beneficiario", id, null);
    }

    private Beneficiario obtener(Long id) {
        return beneficiarioRepository.buscarConComedor(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el beneficiario con id " + id));
    }

    private BeneficiarioDTO aDTO(Beneficiario b) {
        String enmascarado;
        try {
            enmascarado = ServicioCifrado.enmascararDni(cifrado.descifrar(b.getDniCifrado()));
        } catch (IllegalStateException e) {
            log.error("No se pudo descifrar el DNI del beneficiario {} (clave de cifrado cambiada?)", b.getId());
            enmascarado = "********";
        }
        return Mapeador.aDTO(b, enmascarado);
    }
}
