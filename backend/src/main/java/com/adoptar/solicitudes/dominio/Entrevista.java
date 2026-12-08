package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.EntidadAuditada;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Entrevista coordinada entre el refugio y el adoptante para una solicitud (tabla {@code entrevistas}).
 */
@Entity
@Table(name = "entrevistas")
public class Entrevista extends EntidadAuditada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitud_id", nullable = false, unique = true, updatable = false)
    private Solicitud solicitud;

    @Column(nullable = false)
    private Instant fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private ModalidadEntrevista modalidad;

    private String notas;

    @Enumerated(EnumType.STRING)
    @Column(length = 15)
    private ResultadoEntrevista resultado;

    /** Solo para JPA. */
    protected Entrevista() {
    }

    private Entrevista(Solicitud solicitud, Instant fecha, ModalidadEntrevista modalidad, String notas) {
        this.solicitud = solicitud;
        this.fecha = fecha;
        this.modalidad = modalidad;
        this.notas = notas;
    }

    /** Agenda una nueva entrevista para la solicitud. */
    public static Entrevista agendar(Solicitud solicitud, Instant fecha, ModalidadEntrevista modalidad, String notas) {
        return new Entrevista(solicitud, fecha, modalidad, notas);
    }

    /** Registra el resultado de la entrevista realizada y actualiza las notas si se informaron. */
    public void registrarResultado(ResultadoEntrevista resultado, String notas) {
        this.resultado = resultado;
        if (notas != null) {
            this.notas = notas;
        }
    }

    public Long getId() {
        return id;
    }

    public Solicitud getSolicitud() {
        return solicitud;
    }

    public Instant getFecha() {
        return fecha;
    }

    public ModalidadEntrevista getModalidad() {
        return modalidad;
    }

    public String getNotas() {
        return notas;
    }

    public ResultadoEntrevista getResultado() {
        return resultado;
    }
}
