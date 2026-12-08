package com.adoptar.solicitudes.dto;

import com.adoptar.solicitudes.dominio.ModalidadEntrevista;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Datos para agendar una entrevista previa a la decisión sobre una solicitud (CU-17).
 */
public record AgendarEntrevistaRequest(
        @NotNull Instant fecha,
        @NotNull ModalidadEntrevista modalidad,
        String notas
) {
}
