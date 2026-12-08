package com.adoptar.solicitudes.dto;

import com.adoptar.solicitudes.dominio.Adopcion;
import com.adoptar.solicitudes.dominio.Entrevista;
import com.adoptar.solicitudes.dominio.EstadoSolicitud;
import com.adoptar.solicitudes.dominio.Solicitud;
import com.adoptar.solicitudes.dominio.compatibilidad.EvaluacionCompatibilidad;
import java.time.Instant;
import java.util.List;

/**
 * Detalle completo de una solicitud con respuestas, entrevista, adopción y compatibilidad.
 */
public record SolicitudDetalleResponse(
        Long id,
        Long mascotaId,
        String nombreMascota,
        Long refugioId,
        Long adoptanteId,
        EstadoSolicitud estado,
        String motivoRechazo,
        Instant fechaDecision,
        Instant createdAt,
        List<RespuestaResponse> respuestas,
        EntrevistaResponse entrevista,
        AdopcionResponse adopcion,
        EvaluacionCompatibilidad compatibilidad
) {

    public static SolicitudDetalleResponse de(Solicitud solicitud, Entrevista entrevista, Adopcion adopcion,
                                              EvaluacionCompatibilidad compatibilidad) {
        List<RespuestaResponse> respuestasDto = solicitud.getRespuestas().stream()
                .map(RespuestaResponse::de)
                .toList();
        return new SolicitudDetalleResponse(
                solicitud.getId(),
                solicitud.getMascota().getId(),
                solicitud.getMascota().getNombre(),
                solicitud.getMascota().getRefugioId(),
                solicitud.getAdoptanteId(),
                solicitud.getEstado(),
                solicitud.getMotivoRechazo(),
                solicitud.getFechaDecision(),
                solicitud.getCreatedAt(),
                respuestasDto,
                EntrevistaResponse.de(entrevista),
                AdopcionResponse.de(adopcion),
                compatibilidad
        );
    }
}
