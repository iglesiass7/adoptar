package com.adoptar.solicitudes.dominio.compatibilidad;

import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.usuarios.dto.PerfilAdoptanteResponse;

/**
 * Estrategia para evaluar un aspecto específico de compatibilidad entre un adoptante y una mascota.
 */
public interface CriterioCompatibilidad {

    ResultadoCriterio evaluar(PerfilAdoptanteResponse adoptante, Mascota mascota);
}
