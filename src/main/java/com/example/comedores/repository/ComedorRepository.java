package com.example.comedores.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.comedores.model.Comedor;

public interface ComedorRepository extends JpaRepository<Comedor, Long> {

    boolean existsByNombre(String nombre);

    boolean existsByNombreAndIdNot(String nombre, Long id);

    long countByActivoTrue();
}
