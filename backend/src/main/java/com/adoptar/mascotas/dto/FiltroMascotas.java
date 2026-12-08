package com.adoptar.mascotas.dto;

import com.adoptar.mascotas.dominio.Especie;
import com.adoptar.mascotas.dominio.Sexo;
import com.adoptar.mascotas.dominio.Tamanio;

/**
 * Filtros del catálogo (CU-07). Todos son opcionales: un campo en null no filtra.
 *
 * @param edadMaxAnios    edad máxima en años cumplidos; las mascotas sin fecha de nacimiento quedan afuera
 * @param refugioId       solo las de ese refugio (para su panel o su perfil público)
 * @param soloDisponibles true muestra solo las DISPONIBLES; false, todas
 */
public record FiltroMascotas(Especie especie, Tamanio tamanio, Sexo sexo, String provincia,
                             Integer edadMaxAnios, Long refugioId, boolean soloDisponibles) {
}
