package com.example.comedores.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.comedores.dto.ComedorDTO;
import com.example.comedores.dto.ComedorRequest;
import com.example.comedores.exception.RecursoNoEncontradoException;
import com.example.comedores.exception.ReglaNegocioException;
import com.example.comedores.mapper.Mapeador;
import com.example.comedores.model.Comedor;
import com.example.comedores.repository.BeneficiarioRepository;
import com.example.comedores.repository.ComedorRepository;
import com.example.comedores.seguridad.ContextoSeguridad;

@Service
public class ComedorService {

    private final ComedorRepository comedorRepository;
    private final BeneficiarioRepository beneficiarioRepository;
    private final ContextoSeguridad contexto;
    private final AuditoriaService auditoria;

    public ComedorService(ComedorRepository comedorRepository, BeneficiarioRepository beneficiarioRepository,
                              ContextoSeguridad contexto, AuditoriaService auditoria) {
        this.comedorRepository = comedorRepository;
        this.beneficiarioRepository = beneficiarioRepository;
        this.contexto = contexto;
        this.auditoria = auditoria;
    }

    // READ: un responsable solo ve su comedor; admin y consulta ven todos
    @Transactional(readOnly = true)
    public List<ComedorDTO> listar() {
        Long alcance = contexto.comedorParaLeer(null);
        if (alcance != null) {
            return List.of(Mapeador.aDTO(obtener(alcance)));
        }
        return comedorRepository.findAll(Sort.by("nombre")).stream().map(Mapeador::aDTO).toList();
    }
    @Transactional(readOnly = true)
    public ComedorDTO buscarPorId(Long id) {
        contexto.verificarAcceso(id);
        return Mapeador.aDTO(obtener(id));
    }

    // CREATE (solo ADMIN, lo exige el controlador)
    @Transactional
    public ComedorDTO crear(ComedorRequest request) {
        String nombre = request.nombre().trim();
        if (comedorRepository.existsByNombre(nombre)) {
            throw new ReglaNegocioException("Ya existe un comedor con el nombre " + nombre);
        }
        Comedor c = new Comedor();
        copiar(c, request);
        comedorRepository.save(c);
        auditoria.registrar("COMEDOR_CREADO", "Comedor", c.getId(), nombre);
        return Mapeador.aDTO(c);
    }

    // UPDATE
    @Transactional
    public ComedorDTO actualizar(Long id, ComedorRequest request) {
        Comedor c = obtener(id);
        String nombre = request.nombre().trim();
        if (comedorRepository.existsByNombreAndIdNot(nombre, id)) {
            throw new ReglaNegocioException("Ya existe otro comedor con el nombre " + nombre);
        }
        copiar(c, request);
        comedorRepository.save(c);
        auditoria.registrar("COMEDOR_MODIFICADO", "Comedor", c.getId(), nombre);
        return Mapeador.aDTO(c);
    }

    // DELETE
    @Transactional
    public void eliminar(Long id) {
        Comedor c = obtener(id);
        if (beneficiarioRepository.countByComedorId(id) > 0) {
            throw new ReglaNegocioException("No se puede eliminar \"" + c.getNombre()
                    + "\" porque tiene beneficiarios registrados. Desactivalo en su lugar");
        }
        comedorRepository.delete(c);
        auditoria.registrar("COMEDOR_ELIMINADO", "Comedor", id, c.getNombre());
    }

    private Comedor obtener(Long id) {
        return comedorRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el comedor con id " + id));
    }

    private void copiar(Comedor c, ComedorRequest r) {
        c.setNombre(r.nombre().trim());
        c.setDireccion(r.direccion().trim());
        c.setDistrito(r.distrito().trim());
        c.setCapacidad(r.capacidad());
        c.setActivo(r.activo());
    }
}
