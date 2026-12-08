package com.adoptar.solicitudes.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Pedido para iniciar una solicitud de adopción para una mascota (CU-13).
 */
public record CrearSolicitudRequest(
        @NotNull Long mascotaId,
        @Valid List<RespuestaRequest> respuestas
) {
}
