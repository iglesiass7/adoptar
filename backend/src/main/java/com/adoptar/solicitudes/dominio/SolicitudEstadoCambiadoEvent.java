package com.adoptar.solicitudes.dominio;

/**
 * Evento de dominio emitido cuando cambia el estado de una solicitud de adopción.
 */
public record SolicitudEstadoCambiadoEvent(
        Long solicitudId,
        Long adoptanteId,
        Long refugioId,
        String nombreMascota,
        EstadoSolicitud estadoNuevo,
        Long hechoPor,
        String detalle
) {}
