package com.adoptar.solicitudes.dominio;

import com.adoptar.mascotas.dominio.EstadoMascota;
import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.shared.EntidadAuditada;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Solicitud de adopción enviada por un adoptante para una mascota (tabla {@code solicitudes}).
 * <p>
 * Controla las transiciones de su ciclo de vida contra {@link EstadoSolicitud} y coordina los
 * cambios de estado correspondientes sobre la {@link Mascota} asociada.
 */
@Entity
@Table(name = "solicitudes")
public class Solicitud extends EntidadAuditada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mascota_id", nullable = false, updatable = false)
    private Mascota mascota;

    @Column(name = "adoptante_id", nullable = false, updatable = false)
    private Long adoptanteId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoSolicitud estado;

    @Column(name = "motivo_rechazo", length = 500)
    private String motivoRechazo;

    @Column(name = "fecha_decision")
    private Instant fechaDecision;

    @OneToMany(mappedBy = "solicitud", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Respuesta> respuestas = new ArrayList<>();

    /** Solo para JPA. */
    protected Solicitud() {
    }

    private Solicitud(Mascota mascota, Long adoptanteId) {
        this.mascota = mascota;
        this.adoptanteId = adoptanteId;
        this.estado = EstadoSolicitud.ENVIADA;
    }

    /**
     * Regla 1: crea una solicitud en estado {@link EstadoSolicitud#ENVIADA} solo si la mascota
     * está {@link EstadoMascota#DISPONIBLE}.
     *
     * @throws MascotaNoDisponibleException si la mascota no está disponible
     */
    public static Solicitud crear(Mascota mascota, Long adoptanteId) {
        if (mascota.getEstado() != EstadoMascota.DISPONIBLE) {
            throw new MascotaNoDisponibleException();
        }
        return new Solicitud(mascota, adoptanteId);
    }

    /**
     * Agrega una respuesta validando que el valor sea válido para el {@link TipoPregunta}.
     *
     * @throws RespuestaInvalidaException si el valor no respeta el tipo de la pregunta
     */
    public void agregarRespuesta(Pregunta pregunta, String valor) {
        if (!pregunta.getTipo().esValorValido(valor)) {
            throw new RespuestaInvalidaException(pregunta.getTexto(), pregunta.getTipo());
        }
        this.respuestas.add(new Respuesta(this, pregunta, valor.trim()));
    }

    /** Pasa la solicitud de ENVIADA a EN_REVISION. */
    public void tomarEnRevision() {
        cambiarA(EstadoSolicitud.EN_REVISION);
    }

    /** Pasa la solicitud de EN_REVISION a ENTREVISTA. */
    public void pasarAEntrevista() {
        cambiarA(EstadoSolicitud.ENTREVISTA);
    }

    /**
     * Aprueba la solicitud, registra {@code fechaDecision} y reserva la mascota asociada (regla 7).
     */
    public void aprobar() {
        validarTransicion(EstadoSolicitud.APROBADA);
        this.mascota.reservar();
        this.estado = EstadoSolicitud.APROBADA;
        this.fechaDecision = Instant.now();
    }

    /**
     * Rechaza la solicitud exigiendo un motivo no vacío (regla 10) y registra {@code fechaDecision}.
     *
     * @throws TransicionSolicitudInvalidaException si el estado actual no admite rechazo
     * @throws MotivoRechazoObligatorioException     si el motivo es null o está en blanco
     */
    public void rechazar(String motivo) {
        validarTransicion(EstadoSolicitud.RECHAZADA);
        if (motivo == null || motivo.isBlank()) {
            throw new MotivoRechazoObligatorioException();
        }
        this.estado = EstadoSolicitud.RECHAZADA;
        this.motivoRechazo = motivo.trim();
        this.fechaDecision = Instant.now();
    }

    /**
     * Cancela la solicitud por iniciativa del adoptante. Si estaba {@link EstadoSolicitud#APROBADA},
     * libera la mascota para que vuelva a estar disponible (regla 9).
     */
    public void cancelar() {
        validarTransicion(EstadoSolicitud.CANCELADA);
        if (this.estado == EstadoSolicitud.APROBADA) {
            this.mascota.liberar();
        }
        this.estado = EstadoSolicitud.CANCELADA;
    }

    /**
     * Cancela la solicitud porque la mascota fue dada de baja por el refugio (regla 12), sin
     * liberar a la mascota.
     */
    public void cancelarPorBajaDeMascota() {
        validarTransicion(EstadoSolicitud.CANCELADA);
        this.estado = EstadoSolicitud.CANCELADA;
    }

    /** Marca la adopción como completada y actualiza la mascota a ADOPTADA (regla 8). */
    public void completar() {
        validarTransicion(EstadoSolicitud.COMPLETADA);
        this.mascota.marcarAdoptada();
        this.estado = EstadoSolicitud.COMPLETADA;
    }

    /** Expira una solicitud que quedó pendiente sin revisión. */
    public void expirar() {
        cambiarA(EstadoSolicitud.EXPIRADA);
    }

    public boolean esDelAdoptante(Long usuarioId) {
        return this.adoptanteId.equals(usuarioId);
    }

    public boolean esDelRefugio(Long refugioId) {
        return this.mascota.perteneceA(refugioId);
    }

    public boolean estaActiva() {
        return this.estado.esActiva();
    }

    private void cambiarA(EstadoSolicitud destino) {
        validarTransicion(destino);
        this.estado = destino;
    }

    private void validarTransicion(EstadoSolicitud destino) {
        if (!this.estado.puedePasarA(destino)) {
            throw new TransicionSolicitudInvalidaException(this.estado, destino);
        }
    }

    public Long getId() {
        return id;
    }

    public Mascota getMascota() {
        return mascota;
    }

    public Long getAdoptanteId() {
        return adoptanteId;
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public Instant getFechaDecision() {
        return fechaDecision;
    }

    public List<Respuesta> getRespuestas() {
        return Collections.unmodifiableList(respuestas);
    }
}
