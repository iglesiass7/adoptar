package com.adoptar.solicitudes.dominio.compatibilidad;

import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.mascotas.dominio.Tamanio;
import com.adoptar.usuarios.dominio.TipoVivienda;
import com.adoptar.usuarios.dto.PerfilAdoptanteResponse;
import org.springframework.stereotype.Component;

/**
 * Evalúa la adecuación del tipo de vivienda y la disponibilidad de patio frente al tamaño de la mascota.
 */
@Component
public class CriterioEspacioPorTamanio implements CriterioCompatibilidad {

    private static final String NOMBRE = "Espacio y tamaño";
    private static final int MAXIMO = 40;

    @Override
    public ResultadoCriterio evaluar(PerfilAdoptanteResponse adoptante, Mascota mascota) {
        Tamanio tamanio = mascota.getTamanio();
        TipoVivienda vivienda = adoptante.tipoVivienda();
        boolean tienePatio = adoptante.tienePatio();

        if (tamanio == Tamanio.CHICO) {
            return new ResultadoCriterio(NOMBRE, MAXIMO, MAXIMO,
                    "Mascota de tamaño chico: se adapta bien a " + vivienda.name().toLowerCase());
        }

        if (tamanio == Tamanio.MEDIANO) {
            if (vivienda == TipoVivienda.CASA || tienePatio) {
                return new ResultadoCriterio(NOMBRE, MAXIMO, MAXIMO,
                        "Buen espacio disponible para una mascota mediana");
            }
            if (vivienda == TipoVivienda.PH) {
                return new ResultadoCriterio(NOMBRE, 30, MAXIMO,
                        "PH sin patio: espacio aceptable para tamaño mediano");
            }
            return new ResultadoCriterio(NOMBRE, 20, MAXIMO,
                    "Vivienda sin patio para mascota mediana: requerirá paseos frecuentes");
        }

        // Tamanio.GRANDE
        if (vivienda == TipoVivienda.CASA && tienePatio) {
            return new ResultadoCriterio(NOMBRE, MAXIMO, MAXIMO,
                    "Casa con patio ideal para una mascota grande");
        }
        if (vivienda == TipoVivienda.CASA || (vivienda == TipoVivienda.PH && tienePatio)) {
            return new ResultadoCriterio(NOMBRE, 25, MAXIMO,
                    "Espacio moderado para una mascota grande");
        }
        if (tienePatio) {
            return new ResultadoCriterio(NOMBRE, 20, MAXIMO,
                    "Cuenta con patio, aunque la vivienda es acotada para tamaño grande");
        }
        return new ResultadoCriterio(NOMBRE, 10, MAXIMO,
                "Vivienda sin patio para una mascota grande: espacio limitado");
    }
}
