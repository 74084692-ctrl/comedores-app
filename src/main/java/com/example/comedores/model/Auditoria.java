package com.example.comedores.model;

import java.time.LocalDateTime;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Bitacora de auditoria. Es inmutable (solo se inserta) y cada registro incluye el hash del
 * anterior: si alguien altera un registro en la base de datos, la cadena deja de ser valida
 * (INTEGRIDAD y no repudio).
 */
@Entity
@Immutable
@Table(name = "auditoria", indexes = @Index(name = "idx_auditoria_fecha", columnList = "fecha"))
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false, length = 30)
    private String usuario;

    @Column(nullable = false, length = 40)
    private String accion;

    @Column(length = 40)
    private String entidad;

    @Column(length = 40)
    private String entidadId;

    @Column(length = 500)
    private String detalle;

    @Column(length = 45)
    private String ip;

    @Column(nullable = false, length = 64)
    private String hashPrevio;

    @Column(nullable = false, length = 64)
    private String hash;

    public Auditoria() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public String getAccion() { return accion; }
    public void setAccion(String accion) { this.accion = accion; }
    public String getEntidad() { return entidad; }
    public void setEntidad(String entidad) { this.entidad = entidad; }
    public String getEntidadId() { return entidadId; }
    public void setEntidadId(String entidadId) { this.entidadId = entidadId; }
    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getHashPrevio() { return hashPrevio; }
    public void setHashPrevio(String hashPrevio) { this.hashPrevio = hashPrevio; }
    public String getHash() { return hash; }
    public void setHash(String hash) { this.hash = hash; }
}
