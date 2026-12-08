package com.adoptar.solicitudes.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * Datos para registrar la entrega concretada de una mascota adoptada (CU-20).
 */
public record RegistrarEntregaRequest(
        @NotNull LocalDate fechaEntrega,
        String observaciones
) {
}
