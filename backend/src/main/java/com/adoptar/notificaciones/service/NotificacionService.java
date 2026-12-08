package com.adoptar.notificaciones.service;

import com.adoptar.notificaciones.dominio.Notificacion;
import com.adoptar.notificaciones.dominio.TipoNotificacion;
import com.adoptar.notificaciones.dto.NotificacionResponse;
import com.adoptar.notificaciones.repository.NotificacionRepository;
import com.adoptar.shared.exception.RecursoNoEncontradoException;
import com.adoptar.solicitudes.dominio.SolicitudEstadoCambiadoEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Objects;

/**
 * Servicio de aplicación para la gestión de notificaciones.
 * <p>
 * CU-25: genera los avisos automáticos cuando una solicitud cambia de estado.
 * CU-26: cada usuario ve, marca como leídas y borra solo sus propias notificaciones.
 * <p>
 * Implementa el patrón Observer mediante un listener de eventos de Spring ({@link #alCambiarEstadoSolicitud}):
 * el módulo de solicitudes publica su evento y no sabe que este módulo existe.
 */
@Service
@Transactional(readOnly = true)
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

    private final NotificacionRepository notificacionRepository;

    public NotificacionService(NotificacionRepository notificacionRepository) {
        this.notificacionRepository = notificacionRepository;
    }

    /**
     * CU-26: Lista las notificaciones de un usuario ordenadas por fecha descendente.
     */
    public List<NotificacionResponse> obtenerNotificacionesDeUsuario(Long usuarioId, boolean soloNoLeidas) {
        List<Notificacion> notificaciones = soloNoLeidas
                ? notificacionRepository.findByUsuarioIdAndLeidaFalseOrderByCreatedAtDescIdDesc(usuarioId)
                : notificacionRepository.findByUsuarioIdOrderByCreatedAtDescIdDesc(usuarioId);

        return notificaciones.stream()
                .map(NotificacionResponse::desdeEntidad)
                .toList();
    }

    /**
     * Cuenta la cantidad de notificaciones pendientes de leer del usuario.
     */
    public long contarNoLeidas(Long usuarioId) {
        return notificacionRepository.countByUsuarioIdAndLeidaFalse(usuarioId);
    }

    /**
     * Obtiene una notificación del usuario.
     *
     * @throws RecursoNoEncontradoException si no existe o es de otro usuario
     */
    public NotificacionResponse obtenerPorId(Long id, Long usuarioId) {
        return NotificacionResponse.desdeEntidad(buscarDelUsuario(id, usuarioId));
    }

    /**
     * CU-26: Marca una notificación como leída. No hace falta llamar a save(): al terminar
     * la transacción, JPA guarda solo el cambio (y la auditoría actualiza updated_at).
     */
    @Transactional
    public NotificacionResponse marcarComoLeida(Long id, Long usuarioId) {
        Notificacion notificacion = buscarDelUsuario(id, usuarioId);
        notificacion.marcarComoLeida();
        return NotificacionResponse.desdeEntidad(notificacion);
    }

    /**
     * Marca todas las notificaciones pendientes del usuario como leídas.
     * Pasa por la entidad (y no por un UPDATE masivo) para que la regla quede en el dominio
     * y la auditoría actualice updated_at.
     */
    @Transactional
    public void marcarTodasComoLeidas(Long usuarioId) {
        notificacionRepository.findByUsuarioIdAndLeidaFalseOrderByCreatedAtDescIdDesc(usuarioId)
                .forEach(Notificacion::marcarComoLeida);
    }

    /**
     * Elimina una notificación del usuario.
     *
     * @throws RecursoNoEncontradoException si no existe o es de otro usuario
     */
    @Transactional
    public void eliminar(Long id, Long usuarioId) {
        notificacionRepository.delete(buscarDelUsuario(id, usuarioId));
    }

    /**
     * Crea y persiste una nueva notificación. Otros módulos la pueden usar para avisos
     * directos (por ejemplo, un aviso de SISTEMA cuando el admin verifica un refugio).
     */
    @Transactional
    public NotificacionResponse crearNotificacion(Long usuarioId, TipoNotificacion tipo, String mensaje) {
        Notificacion guardada = notificacionRepository.save(Notificacion.crear(usuarioId, tipo, mensaje));
        // Sin el texto: puede tener datos personales (por ejemplo, el motivo de un rechazo)
        log.debug("Notificación {} creada para el usuario {} ({})", guardada.getId(), usuarioId, tipo);
        return NotificacionResponse.desdeEntidad(guardada);
    }

    /**
     * CU-25 · Patrón Observer: escucha los cambios de estado de las solicitudes y genera el aviso,
     * sin que el módulo de solicitudes sepa cómo se guarda o se muestra.
     * <p>
     * El estado nuevo define el tipo de aviso ({@link TipoNotificacion#segun}) y el aviso le llega
     * a la otra parte: si el cambio lo hizo el adoptante (enviar, cancelar), al refugio; si lo hizo
     * el refugio o el sistema (revisar, aprobar, rechazar, dar de baja la mascota, vencer), al adoptante.
     * <p>
     * Dos decisiones importantes:
     * <ul>
     *   <li>{@code AFTER_COMMIT}: el aviso se crea recién cuando se confirmó la transacción que
     *   publicó el evento. Si el cambio de la solicitud se deshace, no se avisa nada.</li>
     *   <li>{@code REQUIRES_NEW}: se guarda en una transacción propia. Si crear el aviso falla,
     *   el cambio de la solicitud ya quedó guardado y no se deshace por eso (Spring deja el error en el log).</li>
     * </ul>
     * {@code fallbackExecution}: si alguien publica el evento fuera de una transacción, igual se avisa.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void alCambiarEstadoSolicitud(SolicitudEstadoCambiadoEvent evento) {
        Long destinatario = aQuienAvisar(evento);
        TipoNotificacion tipo = TipoNotificacion.segun(evento.estadoNuevo());
        log.debug("La solicitud {} pasó a {}: se avisa al usuario {}",
                evento.solicitudId(), evento.estadoNuevo(), destinatario);
        crearNotificacion(destinatario, tipo, tipo.mensaje(evento.nombreMascota(), evento.detalle()));
    }

    /** A la otra parte: si el cambio lo hizo el adoptante, al refugio; si no, al adoptante. */
    private static Long aQuienAvisar(SolicitudEstadoCambiadoEvent evento) {
        boolean loHizoElAdoptante = Objects.equals(evento.hechoPor(), evento.adoptanteId());
        return loHizoElAdoptante ? evento.refugioId() : evento.adoptanteId();
    }

    /**
     * La notificación tiene que ser del usuario. Si es de otro, responde 404 igual que si no
     * existiera: así no se puede averiguar qué ids existen.
     */
    private Notificacion buscarDelUsuario(Long id, Long usuarioId) {
        return notificacionRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Notificación", id));
    }
}
