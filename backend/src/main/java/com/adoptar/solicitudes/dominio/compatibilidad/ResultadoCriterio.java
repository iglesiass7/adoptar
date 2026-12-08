package com.adoptar.solicitudes.dominio.compatibilidad;

/**
 * Resultado parcial de un criterio de compatibilidad entre un adoptante y una mascota.
 */
public record ResultadoCriterio(String nombre, int puntaje, int maximo, String observacion) {
}
