package com.adoptar.solicitudes.dominio.compatibilidad;

import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.usuarios.dto.PerfilAdoptanteResponse;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Orquesta los criterios de compatibilidad registrados y calcula el porcentaje total.
 */
@Component
public class EvaluadorCompatibilidad {

    private final List<CriterioCompatibilidad> criterios;

    public EvaluadorCompatibilidad(List<CriterioCompatibilidad> criterios) {
        this.criterios = List.copyOf(criterios);
    }

    /** Evalúa todos los criterios sobre el perfil del adoptante y la mascota solicitada. */
    public EvaluacionCompatibilidad evaluar(PerfilAdoptanteResponse adoptante, Mascota mascota) {
        List<ResultadoCriterio> resultados = criterios.stream()
                .map(criterio -> criterio.evaluar(adoptante, mascota))
                .toList();

        int puntajeTotal = resultados.stream().mapToInt(ResultadoCriterio::puntaje).sum();
        int puntajeMaximo = resultados.stream().mapToInt(ResultadoCriterio::maximo).sum();
        int porcentaje = puntajeMaximo == 0 ? 0 : (int) Math.round(puntajeTotal * 100.0 / puntajeMaximo);

        return new EvaluacionCompatibilidad(puntajeTotal, puntajeMaximo, porcentaje, resultados);
    }
}
