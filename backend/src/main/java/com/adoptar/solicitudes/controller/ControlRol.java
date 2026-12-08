package com.adoptar.solicitudes.controller;

import com.adoptar.shared.exception.AccesoDenegadoException;
import java.util.Set;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Helper compartido para extraer identidad y validar el claim {@code rol} del JWT en controllers de M3.
 */
final class ControlRol {

    private ControlRol() {
    }

    static Long usuarioId(Jwt token) {
        return Long.valueOf(token.getSubject());
    }

    static String rol(Jwt token) {
        return token.getClaimAsString("rol");
    }

    static Long exigirRol(Jwt token, String... rolesPermitidos) {
        String rolActual = rol(token);
        if (rolActual == null || !Set.of(rolesPermitidos).contains(rolActual)) {
            throw new AccesoDenegadoException("No tenés permiso para realizar esta acción");
        }
        return usuarioId(token);
    }
}
