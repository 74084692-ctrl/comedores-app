package com.example.comedores.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.comedores.dto.InsumoDTO;
import com.example.comedores.dto.InsumoRequest;
import com.example.comedores.exception.RecursoNoEncontradoException;
import com.example.comedores.exception.ReglaNegocioException;
import com.example.comedores.mapper.Mapeador;
import com.example.comedores.model.Comedor;
import com.example.comedores.model.Insumo;
import com.example.comedores.repository.ComedorRepository;
import com.example.comedores.repository.InsumoRepository;
import com.example.comedores.seguridad.ContextoSeguridad;

@Service
public class InsumoService {

    private final InsumoRepository insumoRepository;
    private final ComedorRepository comedorRepository;
    private final ContextoSeguridad contexto;
    private final AuditoriaService auditoria;

    public InsumoService(InsumoRepository insumoRepository, ComedorRepository comedorRepository,
                             ContextoSeguridad contexto, AuditoriaService auditoria) {
        this.insumoRepository = insumoRepository;
        this.comedorRepository = comedorRepository;
        this.contexto = contexto;
        this.auditoria = auditoria;
    }
    @Transactional(readOnly = true)
    public List<InsumoDTO> listar(Long comedorId, boolean soloBajoStock) {
        Long alcance = contexto.comedorParaLeer(comedorId);
        return insumoRepository.listar(alcance).stream()
                .map(Mapeador::aDTO)
                .filter(i -> !soloBajoStock || i.bajoStock())
                .toList();
    }
    @Transactional(readOnly = true)
    public InsumoDTO buscarPorId(Long id) {
        Insumo i = obtener(id);
        contexto.verificarAcceso(i.getComedor().getId());
        return Mapeador.aDTO(i);
    }
    @Transactional
    public InsumoDTO crear(InsumoRequest request) {
        Long comedorId = contexto.comedorParaEscribir(request.comedorId());
        Comedor comedor = comedorRepository.findById(comedorId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el comedor con id " + comedorId));

        String nombre = request.nombre().trim();
        if (insumoRepository.existsByComedorIdAndNombre(comedorId, nombre)) {
            throw new ReglaNegocioException("Ya existe el insumo " + nombre + " en este comedor");
        }
        Insumo i = new Insumo();
        i.setComedor(comedor);
        copiar(i, request);
        insumoRepository.save(i);
        auditoria.registrar("INSUMO_CREADO", "Insumo", i.getId(), nombre);
        return Mapeador.aDTO(i);
    }
    @Transactional
    public InsumoDTO actualizar(Long id, InsumoRequest request) {
        Insumo i = obtener(id);
        Long comedorId = contexto.comedorParaEscribir(i.getComedor().getId());

        String nombre = request.nombre().trim();
        if (insumoRepository.existsByComedorIdAndNombreAndIdNot(comedorId, nombre, id)) {
            throw new ReglaNegocioException("Ya existe otro insumo con el nombre " + nombre);
        }
        copiar(i, request);
        insumoRepository.save(i);
        auditoria.registrar("INSUMO_MODIFICADO", "Insumo", id, nombre + " stock=" + i.getStock());
        return Mapeador.aDTO(i);
    }
    @Transactional
    public void eliminar(Long id) {
        Insumo i = obtener(id);
        contexto.comedorParaEscribir(i.getComedor().getId());
        insumoRepository.delete(i);
        auditoria.registrar("INSUMO_ELIMINADO", "Insumo", id, i.getNombre());
    }

    private Insumo obtener(Long id) {
        return insumoRepository.buscarConComedor(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el insumo con id " + id));
    }

    private void copiar(Insumo i, InsumoRequest r) {
        i.setNombre(r.nombre().trim());
        i.setUnidad(r.unidad().trim());
        i.setStock(r.stock());
        i.setStockMinimo(r.stockMinimo());
        i.setActualizadoEn(LocalDateTime.now());
    }
}
