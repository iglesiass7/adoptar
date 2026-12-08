package com.adoptar.solicitudes.dominio.compatibilidad;

import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.usuarios.dto.PerfilAdoptanteResponse;
import org.springframework.stereotype.Component;

/**
 * Evalúa la cercanía geográfica entre el adoptante y la mascota para facilitar visitas y entrega.
 */
@Component
public class CriterioUbicacion implements CriterioCompatibilidad {

    private static final String NOMBRE = "Ubicación";
    private static final int MAXIMO = 30;

    @Override
    public ResultadoCriterio evaluar(PerfilAdoptanteResponse adoptante, Mascota mascota) {
        boolean mismaProvincia = iguales(adoptante.provincia(), mascota.getProvincia());
        boolean mismaLocalidad = iguales(adoptante.localidad(), mascota.getLocalidad());

        if (mismaProvincia && mismaLocalidad) {
            return new ResultadoCriterio(NOMBRE, MAXIMO, MAXIMO,
                    "Misma localidad y provincia que la mascota");
        }
        if (mismaProvincia) {
            return new ResultadoCriterio(NOMBRE, 20, MAXIMO,
                    "Misma provincia, distinta localidad");
        }
        return new ResultadoCriterio(NOMBRE, 5, MAXIMO,
                "Distinta provincia: requiere coordinar traslado");
    }

    private static boolean iguales(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return a.trim().equalsIgnoreCase(b.trim());
    }
}
