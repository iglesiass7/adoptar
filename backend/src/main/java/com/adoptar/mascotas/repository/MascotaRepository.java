package com.adoptar.mascotas.repository;

import com.adoptar.mascotas.dominio.Mascota;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Acceso a la tabla mascotas. Spring arma la implementación sola.
 * <p>
 * {@link JpaSpecificationExecutor} agrega {@code findAll(Specification, Pageable)}, que usa la
 * búsqueda con filtros armada en {@link MascotaSpecs}.
 */
public interface MascotaRepository extends JpaRepository<Mascota, Long>, JpaSpecificationExecutor<Mascota> {
}
