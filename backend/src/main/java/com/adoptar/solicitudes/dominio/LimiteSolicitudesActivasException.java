package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.exception.ReglaDeNegocioException;

/**
 * Regla 3: un adoptante no puede superar el límite máximo de solicitudes activas simultáneas.
 * Se traduce a HTTP 409.
 */
public class LimiteSolicitudesActivasException extends ReglaDeNegocioException {

    public LimiteSolicitudesActivasException() {
        super("Alcanzaste el límite máximo de solicitudes activas");
    }

    public LimiteSolicitudesActivasException(int maximo) {
        super("No podés tener más de " + maximo + " solicitudes activas al mismo tiempo");
    }
}
