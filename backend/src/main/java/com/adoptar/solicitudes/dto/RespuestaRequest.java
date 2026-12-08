package com.adoptar.solicitudes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Respuesta enviada por el adoptante para una pregunta del cuestionario al crear una solicitud.
 */
public record RespuestaRequest(
        @NotNull Long preguntaId,
        @NotBlank String valor
) {
}
