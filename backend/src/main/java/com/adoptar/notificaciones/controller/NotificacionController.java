package com.adoptar.notificaciones.controller;

import com.adoptar.notificaciones.dto.NotificacionResponse;
import com.adoptar.notificaciones.service.NotificacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para el módulo M5 (Notificaciones).
 * <p>
 * Cualquier usuario logueado (adoptante, refugio o admin) ve y maneja solo sus notificaciones.
 * Quién es el usuario sale siempre del token JWT, nunca de un parámetro o encabezado que
 * mande el cliente (si no, cualquiera podría leer las notificaciones de otro).
 * <p>
 * Casos de uso cubiertos:
 * <ul>
 *   <li>CU-26: Ver mis notificaciones: listarlas (con filtro opcional de no leídas), contarlas,
 *   marcarlas como leídas y borrarlas.</li>
 *   <li>CU-25 (los avisos automáticos) no tiene endpoint: lo genera {@link NotificacionService}
 *   cuando una solicitud cambia de estado.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/notificaciones")
@Tag(name = "Notificaciones", description = "Avisos automáticos a los usuarios ante eventos y cambios de estado de solicitudes")
public class NotificacionController {

    private final NotificacionService notificacionService;

    public NotificacionController(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @GetMapping
    @Operation(summary = "Listar mis notificaciones (CU-26)",
            description = "Las más nuevas primero. Con soloNoLeidas=true devuelve solo las pendientes de leer.")
    public List<NotificacionResponse> listar(@AuthenticationPrincipal Jwt token,
                                             @RequestParam(defaultValue = "false") boolean soloNoLeidas) {
        return notificacionService.obtenerNotificacionesDeUsuario(usuarioId(token), soloNoLeidas);
    }

    @GetMapping("/no-leidas/cantidad")
    @Operation(summary = "Cantidad de notificaciones no leídas",
            description = "Para el numerito de la campanita en el frontend.")
    public long contarNoLeidas(@AuthenticationPrincipal Jwt token) {
        return notificacionService.contarNoLeidas(usuarioId(token));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver una notificación", description = "Responde 404 si no existe o si es de otro usuario.")
    public NotificacionResponse obtener(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        return notificacionService.obtenerPorId(id, usuarioId(token));
    }

    @PatchMapping("/{id}/leida")
    @Operation(summary = "Marcar una notificación como leída (CU-26)",
            description = "Responde 404 si no existe o si es de otro usuario.")
    public NotificacionResponse marcarComoLeida(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        return notificacionService.marcarComoLeida(id, usuarioId(token));
    }

    @PatchMapping("/marcar-todas-leidas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Marcar todas mis notificaciones como leídas")
    public void marcarTodasComoLeidas(@AuthenticationPrincipal Jwt token) {
        notificacionService.marcarTodasComoLeidas(usuarioId(token));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Borrar una notificación", description = "Responde 404 si no existe o si es de otro usuario.")
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        notificacionService.eliminar(id, usuarioId(token));
    }

    /** El id del usuario es el "sub" del token (ver SecurityConfig). */
    private static Long usuarioId(Jwt token) {
        return Long.valueOf(token.getSubject());
    }
}
