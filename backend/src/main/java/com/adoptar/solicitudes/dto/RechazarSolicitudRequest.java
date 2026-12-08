package com.adoptar.solicitudes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Motivo obligatorio para rechazar una solicitud de adopción (CU-18).
 */
public record RechazarSolicitudRequest(
        @NotBlank @Size(max = 500) String motivo
) {
}
