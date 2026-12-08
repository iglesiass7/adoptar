package com.adoptar.solicitudes.dto;

import com.adoptar.solicitudes.dominio.TipoPregunta;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear o actualizar una pregunta del cuestionario de un refugio (CU-12).
 */
public record PreguntaRequest(
        @NotBlank @Size(max = 300) String texto,
        @NotNull TipoPregunta tipo,
        boolean obligatoria,
        short orden
) {
}
