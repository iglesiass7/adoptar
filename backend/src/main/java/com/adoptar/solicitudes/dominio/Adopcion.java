package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.EntidadAuditada;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/**
 * Registro de entrega concretada al completar una adopción (tabla {@code adopciones}).
 */
@Entity
@Table(name = "adopciones")
public class Adopcion extends EntidadAuditada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitud_id", nullable = false, unique = true, updatable = false)
    private Solicitud solicitud;

    @Column(name = "fecha_entrega", nullable = false)
    private LocalDate fechaEntrega;

    private String observaciones;

    /** Solo para JPA. */
    protected Adopcion() {
    }

    private Adopcion(Solicitud solicitud, LocalDate fechaEntrega, String observaciones) {
        this.solicitud = solicitud;
        this.fechaEntrega = fechaEntrega;
        this.observaciones = observaciones;
    }

    /** Registra la entrega física de la mascota asociada a la solicitud aprobada. */
    public static Adopcion registrar(Solicitud solicitud, LocalDate fechaEntrega, String observaciones) {
        return new Adopcion(solicitud, fechaEntrega, observaciones);
    }

    public Long getId() {
        return id;
    }

    public Solicitud getSolicitud() {
        return solicitud;
    }

    public LocalDate getFechaEntrega() {
        return fechaEntrega;
    }

    public String getObservaciones() {
        return observaciones;
    }
}
