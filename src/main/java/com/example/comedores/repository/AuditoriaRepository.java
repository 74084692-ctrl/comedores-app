package com.example.comedores.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.comedores.model.Auditoria;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    Optional<Auditoria> findFirstByOrderByIdDesc();

    @Query("select a from Auditoria a where (:accion is null or a.accion = :accion) order by a.id desc")
    Page<Auditoria> buscar(@Param("accion") String accion, Pageable pageable);

    // Para verificar la cadena de hashes por bloques, en orden ascendente
    Page<Auditoria> findAllByOrderByIdAsc(Pageable pageable);
}
