package com.example.comedores.controller;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.comedores.dto.BeneficiarioActualizarRequest;
import com.example.comedores.dto.BeneficiarioDTO;
import com.example.comedores.dto.BeneficiarioRequest;
import com.example.comedores.dto.Pagina;
import com.example.comedores.service.BeneficiarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/beneficiarios")
public class BeneficiarioController {

    private final BeneficiarioService beneficiarioService;

    public BeneficiarioController(BeneficiarioService beneficiarioService) {
        this.beneficiarioService = beneficiarioService;
    }

    @GetMapping
    public Pagina<BeneficiarioDTO> listar(@RequestParam(required = false) Long comedorId,
                                          @RequestParam(required = false) String texto,
                                          @RequestParam(defaultValue = "0") int pagina,
                                          @RequestParam(defaultValue = "20") int tamano) {
        return beneficiarioService.listar(comedorId, texto, pagina, tamano);
    }

    @GetMapping("/{id}")
    public BeneficiarioDTO buscar(@PathVariable Long id) {
        return beneficiarioService.buscarPorId(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','RESPONSABLE')")
    public ResponseEntity<BeneficiarioDTO> crear(@Valid @RequestBody BeneficiarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(beneficiarioService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RESPONSABLE')")
    public BeneficiarioDTO actualizar(@PathVariable Long id, @Valid @RequestBody BeneficiarioActualizarRequest request) {
        return beneficiarioService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RESPONSABLE')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        beneficiarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
