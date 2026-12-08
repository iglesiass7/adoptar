package com.adoptar.notificaciones.dominio;

import com.adoptar.solicitudes.dominio.EstadoSolicitud;

/**
 * Tipos de notificaciones automáticas del sistema AdoptAR.
 * <p>
 * Se corresponden con los eventos del ciclo de vida de una solicitud de adopción
 * y avisos generales a los usuarios (adoptantes y refugios). Cada tipo sabe armar su texto
 * (ver {@link #mensaje(String, String)}), porque no a todos les llega el mismo aviso:
 * el refugio recibe "Recibiste una nueva solicitud..." y el adoptante "Tu solicitud...".
 */
public enum TipoNotificacion {
    /** El refugio recibe aviso de que ingresó una nueva postulación para su mascota. */
    SOLICITUD_RECIBIDA("Recibiste una nueva solicitud de adopción para %s"),

    /** El adoptante recibe aviso de que el refugio comenzó a revisar su postulación. */
    SOLICITUD_EN_REVISION("El refugio empezó a revisar tu solicitud para %s"),

    /** El adoptante recibe aviso de que se coordinó o agendó una entrevista. */
    ENTREVISTA_PROGRAMADA("Se programó una entrevista por tu solicitud para %s"),

    /** El adoptante recibe aviso de que su postulación fue aprobada (mascota reservada). */
    SOLICITUD_APROBADA("Tu solicitud para %s fue aprobada"),

    /** El adoptante recibe aviso de que su postulación fue rechazada (incluye motivo). */
    SOLICITUD_RECHAZADA("Tu solicitud para %s fue rechazada"),

    /** Aviso cuando una solicitud se cancela. */
    SOLICITUD_CANCELADA("Se canceló la solicitud de adopción para %s"),

    /** Aviso cuando una solicitud pasa 30 días sin revisión y expira automáticamente. */
    SOLICITUD_EXPIRADA("La solicitud para %s venció porque pasaron 30 días sin revisión"),

    /** Notificación final cuando se confirma y concreta la entrega de la mascota. */
    ADOPCION_COMPLETADA("Se concretó la adopción de %s"),

    /** Notificaciones generales del sistema o avisos administrativos: el texto es solo el detalle. */
    SISTEMA(null);

    /** Texto base con un %s para el nombre de la mascota. {@code null} si el tipo no tiene texto propio. */
    private final String plantilla;

    TipoNotificacion(String plantilla) {
        this.plantilla = plantilla;
    }

    /**
     * Qué aviso corresponde a cada estado nuevo de una solicitud.
     * <p>
     * Es un switch sobre el enum sin {@code default}: si el módulo de solicitudes agrega un
     * estado, esto deja de compilar hasta que alguien decida qué aviso le toca.
     */
    public static TipoNotificacion segun(EstadoSolicitud estado) {
        return switch (estado) {
            case ENVIADA -> SOLICITUD_RECIBIDA;
            case EN_REVISION -> SOLICITUD_EN_REVISION;
            case ENTREVISTA -> ENTREVISTA_PROGRAMADA;
            case APROBADA -> SOLICITUD_APROBADA;
            case RECHAZADA -> SOLICITUD_RECHAZADA;
            case CANCELADA -> SOLICITUD_CANCELADA;
            case EXPIRADA -> SOLICITUD_EXPIRADA;
            case COMPLETADA -> ADOPCION_COMPLETADA;
        };
    }

    /**
     * Arma el texto del aviso. Ejemplo: {@code SOLICITUD_RECHAZADA.mensaje("Lola", "no tiene patio")}
     * da "Tu solicitud para Lola fue rechazada: no tiene patio".
     * <p>
     * El detalle (motivo del rechazo, día de la entrevista...) es opcional y va al final.
     * Si el texto supera {@link Notificacion#LARGO_MAXIMO} caracteres, se recorta.
     */
    public String mensaje(String nombreMascota, String detalle) {
        String base = plantilla == null ? "" : plantilla.formatted(nombreOGenerico(nombreMascota));
        String extra = detalle == null ? "" : detalle.strip();

        String texto;
        if (extra.isEmpty()) {
            texto = base;
        } else if (base.isEmpty()) {
            texto = extra;
        } else {
            texto = base + ": " + extra;
        }

        if (texto.length() <= Notificacion.LARGO_MAXIMO) {
            return texto;
        }
        return texto.substring(0, Notificacion.LARGO_MAXIMO - 1) + "…";
    }

    private static String nombreOGenerico(String nombreMascota) {
        return nombreMascota == null || nombreMascota.isBlank() ? "la mascota" : nombreMascota.strip();
    }
}
