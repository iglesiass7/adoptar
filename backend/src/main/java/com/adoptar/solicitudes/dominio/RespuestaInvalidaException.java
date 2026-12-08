package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Se intentó registrar una respuesta cuyo valor no cumple con el {@link TipoPregunta} esperado.
 * Se traduce a HTTP 409.
 */
public class RespuestaInvalidaException extends ReglaDeNegocioException {

    public RespuestaInvalidaException(String mensaje) {
        super(mensaje);
    }

    public RespuestaInvalidaException(String textoPregunta, TipoPregunta tipo) {
        super("Respuesta inválida para la pregunta \"" + textoPregunta + "\" (se esperaba " + tipo + ")");
    }
}
