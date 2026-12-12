package com.example.comedores.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Insumo de cocina (arroz, menestras, etc.) con stock minimo para avisar cuando se esta acabando. */
@Entity
@Table(name = "insumo", uniqueConstraints = @UniqueConstraint(name = "uk_insumo_comedor_nombre", columnNames = { "comedor_id", "nombre" }))
public class Insumo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comedor_id", nullable = false)
    private Comedor comedor;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 20)
    private String unidad;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal stock;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal stockMinimo;

    @Column(nullable = false)
    private LocalDateTime actualizadoEn = LocalDateTime.now();

    public Insumo() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Comedor getComedor() { return comedor; }
    public void setComedor(Comedor comedor) { this.comedor = comedor; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getUnidad() { return unidad; }
    public void setUnidad(String unidad) { this.unidad = unidad; }
    public BigDecimal getStock() { return stock; }
    public void setStock(BigDecimal stock) { this.stock = stock; }
    public BigDecimal getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(BigDecimal stockMinimo) { this.stockMinimo = stockMinimo; }
    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(LocalDateTime actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
