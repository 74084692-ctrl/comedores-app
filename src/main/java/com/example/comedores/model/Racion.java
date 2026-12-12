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
 * Racion entregada. La restriccion unica (beneficiario, fecha, tipo) protege la INTEGRIDAD:
 * una persona no puede recibir dos veces la misma racion el mismo dia.
 */
@Entity
@Table(name = "racion",
        uniqueConstraints = @UniqueConstraint(name = "uk_racion_dia", columnNames = { "beneficiario_id", "fecha", "tipo" }),
        indexes = @Index(name = "idx_racion_comedor_fecha", columnList = "comedor_id, fecha"))
public class Racion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comedor_id", nullable = false)
    private Comedor comedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "beneficiario_id", nullable = false)
    private Beneficiario beneficiario;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoRacion tipo;

    @Column(nullable = false, length = 30)
    private String registradoPor;

    @Column(nullable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    public Racion() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Comedor getComedor() { return comedor; }
    public void setComedor(Comedor comedor) { this.comedor = comedor; }
    public Beneficiario getBeneficiario() { return beneficiario; }
    public void setBeneficiario(Beneficiario beneficiario) { this.beneficiario = beneficiario; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public TipoRacion getTipo() { return tipo; }
    public void setTipo(TipoRacion tipo) { this.tipo = tipo; }
    public String getRegistradoPor() { return registradoPor; }
    public void setRegistradoPor(String registradoPor) { this.registradoPor = registradoPor; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}
