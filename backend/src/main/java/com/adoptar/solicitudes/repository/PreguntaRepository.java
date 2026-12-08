package com.adoptar.solicitudes.repository;

import com.adoptar.solicitudes.dominio.Pregunta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio de preguntas del cuestionario de adopción por refugio.
 */
public interface PreguntaRepository extends JpaRepository<Pregunta, Long> {

    List<Pregunta> findByRefugioIdAndActivaTrueOrderByOrdenAscIdAsc(Long refugioId);

    List<Pregunta> findByRefugioIdOrderByOrdenAscIdAsc(Long refugioId);
}
