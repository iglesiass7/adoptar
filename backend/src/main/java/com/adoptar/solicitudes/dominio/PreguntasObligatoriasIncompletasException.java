package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Regla 5: al enviar una solicitud deben responderse todas las preguntas obligatorias activas del refugio.
 * Se traduce a HTTP 409.
 */
public class PreguntasObligatoriasIncompletasException extends ReglaDeNegocioException {

    public PreguntasObligatoriasIncompletasException() {
        super("Faltan responder preguntas obligatorias del cuestionario");
    }
}
