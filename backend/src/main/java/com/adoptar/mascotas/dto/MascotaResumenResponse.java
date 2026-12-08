package com.adoptar.mascotas.dto;

import com.adoptar.mascotas.dominio.Especie;
import com.adoptar.mascotas.dominio.EstadoMascota;
import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.mascotas.dominio.Sexo;
import com.adoptar.mascotas.dominio.Tamanio;
import java.util.List;

/**
 * Lo que muestra cada mascota en el listado del catálogo: lo justo para una tarjeta.
 * El detalle completo está en {@link MascotaFichaResponse}.
 */
public record MascotaResumenResponse(Long id, String nombre, Especie especie, Sexo sexo, Tamanio tamanio,
                                     Integer edadAproxAnios, String provincia, String localidad,
                                     EstadoMascota estado, String fotoPrincipal) {

    public static MascotaResumenResponse de(Mascota mascota) {
        List<String> fotos = mascota.urlsDeFotos();
        return new MascotaResumenResponse(mascota.getId(), mascota.getNombre(), mascota.getEspecie(),
                mascota.getSexo(), mascota.getTamanio(), mascota.edadAproxEnAnios(), mascota.getProvincia(),
                mascota.getLocalidad(), mascota.getEstado(), fotos.isEmpty() ? null : fotos.get(0));
    }
}
