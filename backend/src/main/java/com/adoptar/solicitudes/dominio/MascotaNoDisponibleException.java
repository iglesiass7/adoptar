package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Regla 1: solo se pueden enviar solicitudes por mascotas en estado DISPONIBLE.
 * Se traduce a HTTP 409.
 */
public class MascotaNoDisponibleException extends ReglaDeNegocioException {

    public MascotaNoDisponibleException() {
        super("La mascota no está disponible para recibir solicitudes");
    }

    public MascotaNoDisponibleException(Long mascotaId) {
        super("La mascota " + mascotaId + " no está disponible para recibir solicitudes");
    }
}
