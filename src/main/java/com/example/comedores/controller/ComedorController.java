package com.example.comedores.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.comedores.dto.ComedorDTO;
import com.example.comedores.dto.ComedorRequest;
import com.example.comedores.service.ComedorService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/comedores")
public class ComedorController {

    private final ComedorService comedorService;

    public ComedorController(ComedorService comedorService) {
        this.comedorService = comedorService;
    }

    @GetMapping
    public List<ComedorDTO> listar() {
        return comedorService.listar();
    }

    @GetMapping("/{id}")
    public ComedorDTO buscar(@PathVariable Long id) {
        return comedorService.buscarPorId(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ComedorDTO> crear(@Valid @RequestBody ComedorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(comedorService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ComedorDTO actualizar(@PathVariable Long id, @Valid @RequestBody ComedorRequest request) {
        return comedorService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        comedorService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
