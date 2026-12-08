package com.adoptar.solicitudes.dto;

import com.adoptar.solicitudes.dominio.Respuesta;
import com.adoptar.solicitudes.dominio.TipoPregunta;

/**
 * Respuesta registrada en una solicitud junto con los datos de la pregunta respondida.
 */
public record RespuestaResponse(
        Long preguntaId,
        String preguntaTexto,
        TipoPregunta tipo,
        String valor
) {

    public static RespuestaResponse de(Respuesta respuesta) {
        return new RespuestaResponse(
                respuesta.getPregunta().getId(),
                respuesta.getPregunta().getTexto(),
                respuesta.getPregunta().getTipo(),
                respuesta.getValor()
        );
    }
}
