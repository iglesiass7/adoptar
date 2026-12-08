package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Regla 2: un adoptante no puede tener más de una solicitud activa por la misma mascota.
 * Se traduce a HTTP 409.
 */
public class SolicitudDuplicadaException extends ReglaDeNegocioException {

    public SolicitudDuplicadaException() {
        super("Ya tenés una solicitud activa para esta mascota");
    }
}
