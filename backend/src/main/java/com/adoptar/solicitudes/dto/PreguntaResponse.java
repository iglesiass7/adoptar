package com.adoptar.solicitudes.dto;

import com.adoptar.solicitudes.dominio.Pregunta;
import com.adoptar.solicitudes.dominio.TipoPregunta;

/**
 * Vista pública o de gestión de una pregunta del cuestionario de un refugio.
 */
public record PreguntaResponse(
        Long id,
        Long refugioId,
        String texto,
        TipoPregunta tipo,
        boolean obligatoria,
        short orden,
        boolean activa
) {

    public static PreguntaResponse de(Pregunta pregunta) {
        return new PreguntaResponse(
                pregunta.getId(),
                pregunta.getRefugioId(),
                pregunta.getTexto(),
                pregunta.getTipo(),
                pregunta.isObligatoria(),
                pregunta.getOrden(),
                pregunta.isActiva()
        );
    }
}
