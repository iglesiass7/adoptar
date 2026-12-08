package com.adoptar.mascotas.dto;

import com.adoptar.mascotas.dominio.Especie;
import com.adoptar.mascotas.dominio.EstadoMascota;
import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.mascotas.dominio.Sexo;
import com.adoptar.mascotas.dominio.Tamanio;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * La ficha completa de una mascota (CU-08), con sus fotos y el refugio que la publicó.
 */
public record MascotaFichaResponse(Long id, String nombre, Especie especie, String raza, Sexo sexo,
                                   Tamanio tamanio, LocalDate fechaNacAprox, Integer edadAproxAnios,
                                   boolean castrado, boolean vacunado, boolean desparasitado,
                                   String descripcion, String provincia, String localidad,
                                   EstadoMascota estado, List<String> fotos, RefugioResumen refugio,
                                   Instant fechaPublicacion) {

    /** Lo mínimo del refugio para mostrar en la ficha. */
    public record RefugioResumen(Long id, String razonSocial) {
    }

    public static MascotaFichaResponse de(Mascota mascota, String razonSocialDelRefugio) {
        return new MascotaFichaResponse(mascota.getId(), mascota.getNombre(), mascota.getEspecie(),
                mascota.getRaza(), mascota.getSexo(), mascota.getTamanio(), mascota.getFechaNacAprox(),
                mascota.edadAproxEnAnios(), mascota.isCastrado(), mascota.isVacunado(),
                mascota.isDesparasitado(), mascota.getDescripcion(), mascota.getProvincia(),
                mascota.getLocalidad(), mascota.getEstado(), mascota.urlsDeFotos(),
                new RefugioResumen(mascota.getRefugioId(), razonSocialDelRefugio),
                mascota.getCreatedAt());
    }
}
