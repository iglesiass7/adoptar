package com.adoptar.solicitudes.service;

import com.adoptar.refugios.service.refugioService;
import com.adoptar.shared.exception.AccesoDenegadoException;
import com.adoptar.shared.exception.RecursoNoEncontradoException;
import com.adoptar.solicitudes.dominio.Pregunta;
import com.adoptar.solicitudes.dto.PreguntaRequest;
import com.adoptar.solicitudes.dto.PreguntaResponse;
import com.adoptar.solicitudes.repository.PreguntaRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CU-12 · Gestión del cuestionario personalizado de cada refugio.
 */
@Service
public class CuestionarioService {

    private final PreguntaRepository preguntas;
    private final refugioService refugioService;

    public CuestionarioService(PreguntaRepository preguntas, refugioService refugioService) {
        this.preguntas = preguntas;
        this.refugioService = refugioService;
    }

    /** Lista las preguntas activas de un refugio, ordenadas por orden y luego id. */
    @Transactional(readOnly = true)
    public List<PreguntaResponse> listarActivas(Long refugioId) {
        refugioService.obtener(refugioId);
        return preguntas.findByRefugioIdAndActivaTrueOrderByOrdenAscIdAsc(refugioId).stream()
                .map(PreguntaResponse::de)
                .toList();
    }

    /** Lista las preguntas propias del refugio autenticado (opcionalmente incluyendo inactivas). */
    @Transactional(readOnly = true)
    public List<PreguntaResponse> listarPropias(Long refugioId, boolean incluirInactivas) {
        List<Pregunta> resultado = incluirInactivas
                ? preguntas.findByRefugioIdOrderByOrdenAscIdAsc(refugioId)
                : preguntas.findByRefugioIdAndActivaTrueOrderByOrdenAscIdAsc(refugioId);
        return resultado.stream().map(PreguntaResponse::de).toList();
    }

    /** Crea una nueva pregunta activa en el cuestionario del refugio. */
    @Transactional
    public PreguntaResponse crear(Long refugioId, PreguntaRequest req) {
        refugioService.obtener(refugioId);
        Pregunta pregunta = Pregunta.crear(refugioId, req.texto(), req.tipo(), req.obligatoria(), req.orden());
        return PreguntaResponse.de(preguntas.save(pregunta));
    }

    /** Actualiza una pregunta existente perteneciente al refugio. */
    @Transactional
    public PreguntaResponse editar(Long preguntaId, Long refugioId, PreguntaRequest req) {
        Pregunta pregunta = buscarDelRefugio(preguntaId, refugioId);
        pregunta.actualizar(req.texto(), req.tipo(), req.obligatoria(), req.orden());
        return PreguntaResponse.de(pregunta);
    }

    /** Desactiva (baja lógica) una pregunta del refugio para preservar respuestas históricas. */
    @Transactional
    public void desactivar(Long preguntaId, Long refugioId) {
        Pregunta pregunta = buscarDelRefugio(preguntaId, refugioId);
        pregunta.desactivar();
    }

    private Pregunta buscarDelRefugio(Long preguntaId, Long refugioId) {
        Pregunta pregunta = preguntas.findById(preguntaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pregunta", preguntaId));
        if (!pregunta.perteneceA(refugioId)) {
            throw new AccesoDenegadoException("Esta pregunta es de otro refugio");
        }
        return pregunta;
    }
}
