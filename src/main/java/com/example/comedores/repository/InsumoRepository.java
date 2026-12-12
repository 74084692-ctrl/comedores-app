package com.example.comedores.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.comedores.model.Insumo;

public interface InsumoRepository extends JpaRepository<Insumo, Long> {

    @Query("select i from Insumo i join fetch i.comedor c where (:comedorId is null or c.id = :comedorId) "
            + "order by i.nombre")
    List<Insumo> listar(@Param("comedorId") Long comedorId);

    @Query("select i from Insumo i join fetch i.comedor where i.id = :id")
    Optional<Insumo> buscarConComedor(@Param("id") Long id);

    boolean existsByComedorIdAndNombre(Long comedorId, String nombre);

    boolean existsByComedorIdAndNombreAndIdNot(Long comedorId, String nombre, Long id);

    @Query("select count(i) from Insumo i where i.stock <= i.stockMinimo "
            + "and (:comedorId is null or i.comedor.id = :comedorId)")
    long contarBajoStock(@Param("comedorId") Long comedorId);
}
