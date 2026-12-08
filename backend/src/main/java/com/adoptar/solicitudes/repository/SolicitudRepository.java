package com.adoptar.solicitudes.repository;

import com.adoptar.solicitudes.dominio.EstadoSolicitud;
import com.adoptar.solicitudes.dominio.Solicitud;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio de solicitudes de adopción.
 */
public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    boolean existsByAdoptanteIdAndMascotaIdAndEstadoIn(Long adoptanteId, Long mascotaId,
                                                       Collection<EstadoSolicitud> estados);

    long countByAdoptanteIdAndEstadoIn(Long adoptanteId, Collection<EstadoSolicitud> estados);

    List<Solicitud> findByMascotaIdAndEstadoIn(Long mascotaId, Collection<EstadoSolicitud> estados);

    Page<Solicitud> findByAdoptanteId(Long adoptanteId, Pageable pageable);

    Page<Solicitud> findByAdoptanteIdAndEstado(Long adoptanteId, EstadoSolicitud estado, Pageable pageable);

    Page<Solicitud> findByMascotaRefugioId(Long refugioId, Pageable pageable);

    Page<Solicitud> findByMascotaRefugioIdAndEstado(Long refugioId, EstadoSolicitud estado, Pageable pageable);

    Page<Solicitud> findByMascotaId(Long mascotaId, Pageable pageable);

    Page<Solicitud> findByMascotaIdAndEstado(Long mascotaId, EstadoSolicitud estado, Pageable pageable);

    List<Solicitud> findByEstadoAndCreatedAtBefore(EstadoSolicitud estado, Instant limite);
}
