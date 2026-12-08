package com.adoptar.mascotas.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Regla 13: toda mascota publicada necesita al menos una foto. Se traduce a HTTP 409.
 * <p>
 * Desde la API casi nunca llega acá, porque la validación del request ya responde 400;
 * esto protege al dominio si alguien lo usa desde otro lado.
 */
public class MascotaSinFotoException extends ReglaDeNegocioException {

    public MascotaSinFotoException() {
        super("La mascota necesita al menos una foto");
    }
}
