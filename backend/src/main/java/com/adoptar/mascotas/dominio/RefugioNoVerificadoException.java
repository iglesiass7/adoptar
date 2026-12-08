package com.adoptar.mascotas.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Regla 11: un refugio que todavía no fue verificado por un administrador no puede publicar
 * mascotas. Se traduce a HTTP 409.
 */
public class RefugioNoVerificadoException extends ReglaDeNegocioException {

    public RefugioNoVerificadoException() {
        super("Tu refugio todavía no fue verificado por un administrador: hasta entonces no puede publicar mascotas");
    }
}
