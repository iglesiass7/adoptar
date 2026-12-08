package com.adoptar.solicitudes.dominio.compatibilidad;

import java.util.List;

/**
 * Resultado agregado de evaluar todos los criterios de compatibilidad disponibles.
 */
public record EvaluacionCompatibilidad(
        int puntajeTotal,
        int puntajeMaximo,
        int porcentaje,
        List<ResultadoCriterio> criterios
) {
}
