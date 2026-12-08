package com.adoptar.notificaciones.dominio;

/**
 * Evento de dominio emitido ante un cambio de estado en una solicitud de adopción.
 * <p>
 * Implementa el patrón Observer: el caso de uso que cambia el estado de la solicitud
 * publica este evento, y el módulo de notificaciones lo escucha para generar el aviso
 * correspondiente sin acoplar ambos módulos.
 * <p>
 * Cómo publicarlo desde un service con {@code @Transactional}:
 * {@code eventos.publishEvent(new SolicitudEstadoCambiadoEvent(adoptanteId, solicitudId,
 * TipoNotificacion.SOLICITUD_RECHAZADA, "Lola", "RECHAZADA", "no tiene patio"))}.
 * El aviso se crea recién cuando esa transacción se confirma.
 *
 * @param usuarioDestinatarioId a quién le llega el aviso (adoptante o refugio)
 * @param solicitudId           la solicitud que cambió (para los logs)
 * @param tipo                  qué pasó; define el texto del aviso
 * @param nombreMascota         la mascota de la solicitud
 * @param nuevoEstado           el estado al que pasó la solicitud (para los logs)
 * @param detalle               opcional: motivo del rechazo, día de la entrevista, etc.
 */
public record SolicitudEstadoCambiadoEvent(
        Long usuarioDestinatarioId,
        Long solicitudId,
        TipoNotificacion tipo,
        String nombreMascota,
        String nuevoEstado,
        String detalle
) {}
