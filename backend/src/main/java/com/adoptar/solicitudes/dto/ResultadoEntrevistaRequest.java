package com.adoptar.solicitudes.dto;

import com.adoptar.solicitudes.dominio.ResultadoEntrevista;
import jakarta.validation.constraints.NotNull;

/**
 * Resultado y notas opcionales de una entrevista ya realizada (CU-17).
 */
public record ResultadoEntrevistaRequest(
        @NotNull ResultadoEntrevista resultado,
        String notas
) {
}
