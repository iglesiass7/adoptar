package com.adoptar.mascotas.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Se intentó un cambio de estado que el ciclo de vida no permite, por ejemplo dar de baja una
 * mascota ya ADOPTADA o adoptar una que no estaba RESERVADA. Se traduce a HTTP 409.
 */
public class CambioDeEstadoInvalidoException extends ReglaDeNegocioException {

    public CambioDeEstadoInvalidoException(EstadoMascota actual, EstadoMascota destino) {
        super("Una mascota " + actual + " no puede pasar a " + destino);
    }
}
