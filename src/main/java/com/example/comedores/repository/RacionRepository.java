package com.example.comedores.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.comedores.model.Racion;
import com.example.comedores.model.TipoRacion;

public interface RacionRepository extends JpaRepository<Racion, Long> {

    @Query("select r from Racion r join fetch r.beneficiario b join fetch r.comedor c "
            + "where r.fecha = :fecha and (:comedorId is null or c.id = :comedorId) "
            + "order by r.creadoEn desc")
    List<Racion> listarPorFecha(@Param("fecha") LocalDate fecha, @Param("comedorId") Long comedorId);

    @Query("select r from Racion r join fetch r.beneficiario join fetch r.comedor where r.id = :id")
    Optional<Racion> buscarConDetalle(@Param("id") Long id);

    boolean existsByBeneficiarioId(Long beneficiarioId);

    boolean existsByBeneficiarioIdAndFechaAndTipo(Long beneficiarioId, LocalDate fecha, TipoRacion tipo);

    @Query("select count(r) from Racion r where r.fecha between :desde and :hasta "
            + "and (:comedorId is null or r.comedor.id = :comedorId)")
    long contarEntre(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta,
                     @Param("comedorId") Long comedorId);

    // Cuenta personas distintas atendidas en un rango (beneficiarios alcanzados)
    @Query("select count(distinct r.beneficiario.id) from Racion r where r.fecha between :desde and :hasta "
            + "and (:comedorId is null or r.comedor.id = :comedorId)")
    long contarPersonasEntre(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta,
                             @Param("comedorId") Long comedorId);
}
