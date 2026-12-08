package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.EntidadAuditada;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Respuesta dada por un adoptante a una {@link Pregunta} dentro de una {@link Solicitud}
 * (tabla {@code respuestas}).
 */
@Entity
@Table(name = "respuestas")
public class Respuesta extends EntidadAuditada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitud_id", nullable = false, updatable = false)
    private Solicitud solicitud;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pregunta_id", nullable = false, updatable = false)
    private Pregunta pregunta;

    @Column(nullable = false)
    private String valor;

    /** Solo para JPA. */
    protected Respuesta() {
    }

    Respuesta(Solicitud solicitud, Pregunta pregunta, String valor) {
        this.solicitud = solicitud;
        this.pregunta = pregunta;
        this.valor = valor;
    }

    public Long getId() {
        return id;
    }

    public Solicitud getSolicitud() {
        return solicitud;
    }

    public Pregunta getPregunta() {
        return pregunta;
    }

    public String getValor() {
        return valor;
    }
}
