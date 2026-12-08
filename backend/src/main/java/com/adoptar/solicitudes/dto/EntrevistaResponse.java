package com.adoptar.solicitudes.dto;

import com.adoptar.solicitudes.dominio.Entrevista;
import com.adoptar.solicitudes.dominio.ModalidadEntrevista;
import com.adoptar.solicitudes.dominio.ResultadoEntrevista;
import java.time.Instant;

/**
 * Datos de la entrevista asociada a una solicitud.
 */
public record EntrevistaResponse(
        Long id,
        Instant fecha,
        ModalidadEntrevista modalidad,
        String notas,
        ResultadoEntrevista resultado
) {

    public static EntrevistaResponse de(Entrevista entrevista) {
        if (entrevista == null) {
            return null;
        }
        return new EntrevistaResponse(
                entrevista.getId(),
                entrevista.getFecha(),
                entrevista.getModalidad(),
                entrevista.getNotas(),
                entrevista.getResultado()
        );
    }
}
