package com.adoptar.solicitudes.dominio.compatibilidad;

import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.usuarios.dto.PerfilAdoptanteResponse;
import org.springframework.stereotype.Component;

/**
 * Evalúa si el adoptante convive con otras mascotas que requieran un proceso de adaptación.
 */
@Component
public class CriterioConvivencia implements CriterioCompatibilidad {

    private static final String NOMBRE = "Convivencia";
    private static final int MAXIMO = 30;

    @Override
    public ResultadoCriterio evaluar(PerfilAdoptanteResponse adoptante, Mascota mascota) {
        if (!adoptante.otrasMascotas()) {
            return new ResultadoCriterio(NOMBRE, MAXIMO, MAXIMO,
                    "No convive con otras mascotas");
        }
        return new ResultadoCriterio(NOMBRE, 15, MAXIMO,
                "Ya convive con otras mascotas: conviene evaluar la adaptación con " + mascota.getNombre());
    }
}
