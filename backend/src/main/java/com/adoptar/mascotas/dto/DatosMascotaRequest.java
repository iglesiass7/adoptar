package com.adoptar.mascotas.dto;

import com.adoptar.mascotas.dominio.DatosMascota;
import com.adoptar.mascotas.dominio.Especie;
import com.adoptar.mascotas.dominio.Sexo;
import com.adoptar.mascotas.dominio.Tamanio;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * Datos de una mascota para publicarla (CU-06) o editarla (CU-09).
 * <p>
 * No tiene campos "estado" ni "refugioId" a propósito: la mascota siempre nace DISPONIBLE y el
 * refugio es el del token, aunque el cliente mande otra cosa.
 * <p>
 * Provincia y localidad son opcionales: si no vienen, se usa la ubicación del refugio.
 */
public record DatosMascotaRequest(
        @NotBlank @Size(max = 80) String nombre,
        @NotNull Especie especie,
        @Size(max = 80) String raza,
        @NotNull Sexo sexo,
        @NotNull Tamanio tamanio,
        @PastOrPresent LocalDate fechaNacAprox,
        // Regla 13: las tres respuestas de salud son obligatorias
        @NotNull Boolean castrado,
        @NotNull Boolean vacunado,
        @NotNull Boolean desparasitado,
        @Size(max = 2000) String descripcion,
        @Size(max = 60) String provincia,
        @Size(max = 80) String localidad,
        // Regla 13: al menos una foto. Se guarda la URL de la imagen, no la imagen.
        @NotEmpty @Size(max = 10)
        List<@NotBlank @Size(max = 500)
             @Pattern(regexp = "^https?://\\S+$", message = "debe ser una URL que empiece con http:// o https://")
             String> fotos) {

    /** Pasa los datos al dominio. Si no vino la ubicación, usa la del refugio. */
    public DatosMascota aDominio(String provinciaDelRefugio, String localidadDelRefugio) {
        return new DatosMascota(nombre, especie, textoONull(raza), sexo, tamanio, fechaNacAprox,
                castrado, vacunado, desparasitado, textoONull(descripcion),
                tieneTexto(provincia) ? provincia : provinciaDelRefugio,
                tieneTexto(localidad) ? localidad : localidadDelRefugio,
                fotos);
    }

    private static boolean tieneTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    private static String textoONull(String valor) {
        return tieneTexto(valor) ? valor.trim() : null;
    }
}
