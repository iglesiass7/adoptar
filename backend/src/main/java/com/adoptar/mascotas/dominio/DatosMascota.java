package com.adoptar.mascotas.dominio;

import java.time.LocalDate;
import java.util.List;

/**
 * Los datos descriptivos de una mascota, tal como los carga el refugio.
 * <p>
 * Agruparlos en un objeto evita constructores y métodos con 13 parámetros sueltos.
 * El estado NO está acá a propósito: solo cambia con las transiciones de {@link Mascota}.
 */
public record DatosMascota(String nombre, Especie especie, String raza, Sexo sexo, Tamanio tamanio,
                           LocalDate fechaNacAprox, boolean castrado, boolean vacunado, boolean desparasitado,
                           String descripcion, String provincia, String localidad, List<String> fotos) {
}
