package com.adoptar.solicitudes.dto;

import com.adoptar.solicitudes.dominio.Adopcion;
import java.time.LocalDate;

/**
 * Datos de la entrega registrada al completar una adopción.
 */
public record AdopcionResponse(
        Long id,
        LocalDate fechaEntrega,
        String observaciones
) {

    public static AdopcionResponse de(Adopcion adopcion) {
        if (adopcion == null) {
            return null;
        }
        return new AdopcionResponse(
                adopcion.getId(),
                adopcion.getFechaEntrega(),
                adopcion.getObservaciones()
        );
    }
}
