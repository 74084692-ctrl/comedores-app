package com.example.comedores.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Persona que recibe raciones. El DNI es un dato personal: se guarda CIFRADO (AES-256-GCM) y
 * ademas un hash (HMAC-SHA-256) que permite buscar y evitar duplicados sin descifrar.
 */
@Entity
@Table(name = "beneficiario",
        uniqueConstraints = @UniqueConstraint(name = "uk_beneficiario_comedor_dni", columnNames = { "comedor_id", "dni_hash" }),
        indexes = @Index(name = "idx_beneficiario_nombre", columnList = "nombre_completo"))
public class Beneficiario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comedor_id", nullable = false)
    private Comedor comedor;

    @Column(name = "nombre_completo", nullable = false, length = 120)
    private String nombreCompleto;

    @Column(name = "dni_cifrado", nullable = false, length = 200)
    private String dniCifrado;

    @Column(name = "dni_hash", nullable = false, length = 64)
    private String dniHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaBeneficiario categoria;

    /** Ley 29733: consentimiento para el tratamiento de datos personales. */
    @Column(nullable = false)
    private boolean consentimiento;

    private LocalDate fechaConsentimiento;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(nullable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    public Beneficiario() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Comedor getComedor() { return comedor; }
    public void setComedor(Comedor comedor) { this.comedor = comedor; }
    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getDniCifrado() { return dniCifrado; }
    public void setDniCifrado(String dniCifrado) { this.dniCifrado = dniCifrado; }
    public String getDniHash() { return dniHash; }
    public void setDniHash(String dniHash) { this.dniHash = dniHash; }
    public CategoriaBeneficiario getCategoria() { return categoria; }
    public void setCategoria(CategoriaBeneficiario categoria) { this.categoria = categoria; }
    public boolean isConsentimiento() { return consentimiento; }
    public void setConsentimiento(boolean consentimiento) { this.consentimiento = consentimiento; }
    public LocalDate getFechaConsentimiento() { return fechaConsentimiento; }
    public void setFechaConsentimiento(LocalDate fechaConsentimiento) { this.fechaConsentimiento = fechaConsentimiento; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}
