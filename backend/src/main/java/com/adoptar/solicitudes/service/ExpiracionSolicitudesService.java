package com.adoptar.solicitudes.service;

import com.adoptar.solicitudes.dominio.EstadoSolicitud;
import com.adoptar.solicitudes.dominio.Solicitud;
import com.adoptar.solicitudes.dominio.SolicitudEstadoCambiadoEvent;
import com.adoptar.solicitudes.repository.SolicitudRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CU-21 · Tarea programada que expira solicitudes en estado ENVIADA sin revisión tras 30 días.
 */
@Service
public class ExpiracionSolicitudesService {

    private static final int DIAS_PARA_EXPIRAR = 30;
    private static final String DETALLE_EXPIRACION = "Expiró tras 30 días sin revisión";

    private final SolicitudRepository solicitudes;
    private final ApplicationEventPublisher eventos;

    public ExpiracionSolicitudesService(SolicitudRepository solicitudes, ApplicationEventPublisher eventos) {
        this.solicitudes = solicitudes;
        this.eventos = eventos;
    }

    /** Ejecución diaria a las 03:00 hs para expirar solicitudes vencidas. */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public int expirarVencidas() {
        return expirarAnterioresA(Instant.now().minus(DIAS_PARA_EXPIRAR, ChronoUnit.DAYS));
    }

    /** Expira todas las solicitudes en estado ENVIADA creadas antes de {@code limite}. */
    @Transactional
    public int expirarAnterioresA(Instant limite) {
        List<Solicitud> vencidas = solicitudes.findByEstadoAndCreatedAtBefore(EstadoSolicitud.ENVIADA, limite);
        for (Solicitud solicitud : vencidas) {
            solicitud.expirar();
            eventos.publishEvent(new SolicitudEstadoCambiadoEvent(
                    solicitud.getId(),
                    solicitud.getAdoptanteId(),
                    solicitud.getMascota().getRefugioId(),
                    solicitud.getMascota().getNombre(),
                    EstadoSolicitud.EXPIRADA,
                    null,
                    DETALLE_EXPIRACION
            ));
        }
        return vencidas.size();
    }
}
