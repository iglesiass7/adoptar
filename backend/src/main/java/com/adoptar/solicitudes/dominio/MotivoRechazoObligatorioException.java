package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Regla 10: todo rechazo de solicitud debe incluir un motivo no vacío.
 * Se traduce a HTTP 409.
 */
public class MotivoRechazoObligatorioException extends ReglaDeNegocioException {

    public MotivoRechazoObligatorioException() {
        super("El motivo de rechazo es obligatorio");
    }
}
