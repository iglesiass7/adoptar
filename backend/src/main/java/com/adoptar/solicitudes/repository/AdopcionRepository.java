package com.adoptar.solicitudes.repository;

import com.adoptar.solicitudes.dominio.Adopcion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio de adopciones concretadas.
 */
public interface AdopcionRepository extends JpaRepository<Adopcion, Long> {

    Optional<Adopcion> findBySolicitudId(Long solicitudId);
}
