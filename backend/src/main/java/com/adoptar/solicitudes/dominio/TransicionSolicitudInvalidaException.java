package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Se intentó un cambio de estado en una solicitud que el ciclo de vida no permite.
 * Se traduce a HTTP 409.
 */
public class TransicionSolicitudInvalidaException extends ReglaDeNegocioException {

    public TransicionSolicitudInvalidaException(EstadoSolicitud actual, EstadoSolicitud destino) {
        super("Una solicitud " + actual + " no puede pasar a " + destino);
    }

    public TransicionSolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
