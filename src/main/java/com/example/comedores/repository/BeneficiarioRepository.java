package com.example.comedores.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.comedores.model.Beneficiario;

public interface BeneficiarioRepository extends JpaRepository<Beneficiario, Long> {

    // comedorId = null significa "todos los comedores" (solo lo usan ADMIN y CONSULTA)
    @Query(value = "select b from Beneficiario b join fetch b.comedor c "
            + "where (:comedorId is null or c.id = :comedorId) "
            + "and (:texto is null or lower(b.nombreCompleto) like lower(concat('%', :texto, '%'))) "
            + "order by b.nombreCompleto",
            countQuery = "select count(b) from Beneficiario b "
            + "where (:comedorId is null or b.comedor.id = :comedorId) "
            + "and (:texto is null or lower(b.nombreCompleto) like lower(concat('%', :texto, '%')))")
    Page<Beneficiario> buscar(@Param("comedorId") Long comedorId, @Param("texto") String texto, Pageable pageable);

    @Query("select b from Beneficiario b join fetch b.comedor where b.id = :id")
    java.util.Optional<Beneficiario> buscarConComedor(@Param("id") Long id);

    boolean existsByComedorIdAndDniHash(Long comedorId, String dniHash);

    @Query("select count(b) from Beneficiario b where b.activo = true "
            + "and (:comedorId is null or b.comedor.id = :comedorId)")
    long contarActivos(@Param("comedorId") Long comedorId);

    long countByComedorId(Long comedorId);
}
