package com.adoptar.solicitudes.dto;

import com.adoptar.solicitudes.dominio.EstadoSolicitud;
import com.adoptar.solicitudes.dominio.Solicitud;
import java.time.Instant;

/**
 * Resumen de una solicitud para listados paginados de adoptantes y refugios (CU-14 y CU-23).
 */
public record SolicitudResumenResponse(
        Long id,
        Long mascotaId,
        String nombreMascota,
        Long refugioId,
        Long adoptanteId,
        String nombreAdoptante,
        EstadoSolicitud estado,
        Instant createdAt,
        Instant fechaDecision
) {

    public static SolicitudResumenResponse de(Solicitud solicitud, String nombreAdoptante) {
        return new SolicitudResumenResponse(
                solicitud.getId(),
                solicitud.getMascota().getId(),
                solicitud.getMascota().getNombre(),
                solicitud.getMascota().getRefugioId(),
                solicitud.getAdoptanteId(),
                nombreAdoptante,
                solicitud.getEstado(),
                solicitud.getCreatedAt(),
                solicitud.getFechaDecision()
        );
    }
}
