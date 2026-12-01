package com.eventpass.ordenes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Orden de compra: quién compró cuántas entradas para qué evento.
 *
 * Al separar en microservicios, el usuario y el evento viven en otras BD,
 * así que se guardan solo sus ids y una copia del nombre al momento de la
 * compra (patrón "snapshot"), en lugar de relaciones JPA.
 */
@Entity
@Table(name = "ordenes")
public class Orden {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "usuario_nombre", nullable = false)
    private String usuarioNombre;

    @Column(name = "evento_id", nullable = false)
    private Long eventoId;

    @Column(name = "evento_nombre", nullable = false)
    private String eventoNombre;

    @Column(nullable = false)
    private int cantidad;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoOrden estado;

    @Column(nullable = false)
    private LocalDateTime fecha;

    protected Orden() {
    }

    public Orden(Long usuarioId, String usuarioNombre, Long eventoId, String eventoNombre,
                 int cantidad, BigDecimal total) {
        this.usuarioId = usuarioId;
        this.usuarioNombre = usuarioNombre;
        this.eventoId = eventoId;
        this.eventoNombre = eventoNombre;
        this.cantidad = cantidad;
        this.total = total;
        this.estado = EstadoOrden.ACEPTADA;
        this.fecha = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public Long getEventoId() {
        return eventoId;
    }

    public String getEventoNombre() {
        return eventoNombre;
    }

    public int getCantidad() {
        return cantidad;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public EstadoOrden getEstado() {
        return estado;
    }

    public void setEstado(EstadoOrden estado) {
        this.estado = estado;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

}
