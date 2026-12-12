package com.example.comedores.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.comedores.dto.RacionDTO;
import com.example.comedores.dto.RacionRequest;
import com.example.comedores.service.RacionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/raciones")
public class RacionController {

    private final RacionService racionService;

    public RacionController(RacionService racionService) {
        this.racionService = racionService;
    }

    @GetMapping
    public List<RacionDTO> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Long comedorId) {
        return racionService.listar(fecha, comedorId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','RESPONSABLE')")
    public ResponseEntity<RacionDTO> registrar(@Valid @RequestBody RacionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(racionService.registrar(request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RESPONSABLE')")
    public ResponseEntity<Void> anular(@PathVariable Long id) {
        racionService.anular(id);
        return ResponseEntity.noContent().build();
    }
}
