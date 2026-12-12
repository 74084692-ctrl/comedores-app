package com.example.comedores.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.comedores.config.Tiempo;
import com.example.comedores.dto.RacionDTO;
import com.example.comedores.dto.RacionRequest;
import com.example.comedores.exception.RecursoNoEncontradoException;
import com.example.comedores.exception.ReglaNegocioException;
import com.example.comedores.mapper.Mapeador;
import com.example.comedores.model.Beneficiario;
import com.example.comedores.model.Racion;
import com.example.comedores.repository.BeneficiarioRepository;
import com.example.comedores.repository.RacionRepository;
import com.example.comedores.seguridad.ContextoSeguridad;

@Service
public class RacionService {

    private static final int DIAS_ATRAS_PERMITIDOS = 3;

    private final RacionRepository racionRepository;
    private final BeneficiarioRepository beneficiarioRepository;
    private final ContextoSeguridad contexto;
    private final AuditoriaService auditoria;

    public RacionService(RacionRepository racionRepository, BeneficiarioRepository beneficiarioRepository,
                             ContextoSeguridad contexto, AuditoriaService auditoria) {
        this.racionRepository = racionRepository;
        this.beneficiarioRepository = beneficiarioRepository;
        this.contexto = contexto;
        this.auditoria = auditoria;
    }

    // READ: raciones de un dia (por defecto hoy)
    @Transactional(readOnly = true)
    public List<RacionDTO> listar(LocalDate fecha, Long comedorId) {
        Long alcance = contexto.comedorParaLeer(comedorId);
        LocalDate dia = fecha == null ? Tiempo.hoy() : fecha;
        return racionRepository.listarPorFecha(dia, alcance).stream().map(Mapeador::aDTO).toList();
    }

    // CREATE: registrar que una persona recibio una racion
    @Transactional
    public RacionDTO registrar(RacionRequest request) {
        Beneficiario b = beneficiarioRepository.buscarConComedor(request.beneficiarioId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el beneficiario con id " + request.beneficiarioId()));
        Long comedorId = b.getComedor().getId();
        // Control de acceso por objeto: el beneficiario debe ser del comedor del usuario
        contexto.comedorParaEscribir(comedorId);

        if (!b.isActivo()) {
            throw new ReglaNegocioException("El beneficiario esta desactivado");
        }
        if (!b.getComedor().isActivo()) {
            throw new ReglaNegocioException("El comedor esta desactivado");
        }

        LocalDate hoy = Tiempo.hoy();
        LocalDate fecha = request.fecha() == null ? hoy : request.fecha();
        if (fecha.isAfter(hoy)) {
            throw new ReglaNegocioException("No se pueden registrar raciones con fecha futura");
        }
        if (fecha.isBefore(hoy.minusDays(DIAS_ATRAS_PERMITIDOS))) {
            throw new ReglaNegocioException("Solo se pueden registrar raciones de los ultimos "
                    + DIAS_ATRAS_PERMITIDOS + " dias");
        }
        // Regla de integridad: una racion de cada tipo por persona y por dia
        if (racionRepository.existsByBeneficiarioIdAndFechaAndTipo(b.getId(), fecha, request.tipo())) {
            throw new ReglaNegocioException("Esta persona ya recibio esa racion en esa fecha");
        }

        Racion r = new Racion();
        r.setComedor(b.getComedor());
        r.setBeneficiario(b);
        r.setFecha(fecha);
        r.setTipo(request.tipo());
        r.setRegistradoPor(contexto.nombreUsuario());
        racionRepository.save(r);

        auditoria.registrar("RACION_REGISTRADA", "Racion", r.getId(), "beneficiario=" + b.getId() + ", " + r.getTipo());
        return Mapeador.aDTO(r);
    }

    // DELETE: anular un registro hecho por error
    @Transactional
    public void anular(Long id) {
        Racion r = racionRepository.buscarConDetalle(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la racion con id " + id));
        contexto.comedorParaEscribir(r.getComedor().getId());

        // El responsable solo corrige el mismo dia; despues solo el administrador
        if (!contexto.esAdmin() && !r.getFecha().equals(Tiempo.hoy())) {
            throw new ReglaNegocioException("Solo se puede anular una racion registrada hoy. Pide ayuda al administrador");
        }
        racionRepository.delete(r);
        auditoria.registrar("RACION_ANULADA", "Racion", id, "fecha=" + r.getFecha());
    }
}
