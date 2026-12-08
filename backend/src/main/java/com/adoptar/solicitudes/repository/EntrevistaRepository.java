package com.adoptar.solicitudes.repository;

import com.adoptar.solicitudes.dominio.Entrevista;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio de entrevistas agendadas para solicitudes de adopción.
 */
public interface EntrevistaRepository extends JpaRepository<Entrevista, Long> {

    Optional<Entrevista> findBySolicitudId(Long solicitudId);
}
