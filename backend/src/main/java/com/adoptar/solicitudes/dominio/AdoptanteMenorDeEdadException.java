package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Regla 5: solo mayores de 18 años pueden enviar solicitudes de adopción.
 * Se traduce a HTTP 409.
 */
public class AdoptanteMenorDeEdadException extends ReglaDeNegocioException {

    public AdoptanteMenorDeEdadException() {
        super("Tenés que ser mayor de 18 años para enviar una solicitud de adopción");
    }
}
