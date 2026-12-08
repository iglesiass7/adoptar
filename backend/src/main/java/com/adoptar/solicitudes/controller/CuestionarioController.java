package com.adoptar.solicitudes.controller;

import com.adoptar.solicitudes.dto.PreguntaRequest;
import com.adoptar.solicitudes.dto.PreguntaResponse;
import com.adoptar.solicitudes.service.CuestionarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cuestionario de adopción por refugio (CU-12).
 */
@RestController
@RequestMapping("/api/v1/preguntas")
@Tag(name = "Cuestionario", description = "Preguntas personalizadas de cada refugio para solicitudes de adopción")
public class CuestionarioController {

    private final CuestionarioService cuestionarioService;

    public CuestionarioController(CuestionarioService cuestionarioService) {
        this.cuestionarioService = cuestionarioService;
    }

    @GetMapping
    @Operation(summary = "Listar preguntas activas de un refugio (CU-12)",
            description = "Devuelve las preguntas activas del cuestionario del refugio ordenadas por orden e id. "
                    + "Responde 404 si el refugio no existe.")
    public List<PreguntaResponse> listarActivas(@RequestParam Long refugioId) {
        return cuestionarioService.listarActivas(refugioId);
    }

    @GetMapping("/mias")
    @Operation(summary = "Listar mis preguntas (CU-12)",
            description = "Solo refugios. Lista las preguntas del refugio autenticado; opcionalmente incluye las desactivadas.")
    public List<PreguntaResponse> listarPropias(@AuthenticationPrincipal Jwt token,
                                                @RequestParam(defaultValue = "false") boolean incluirInactivas) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        return cuestionarioService.listarPropias(refugioId, incluirInactivas);
    }

    @PostMapping
    @Operation(summary = "Crear pregunta (CU-12)",
            description = "Solo refugios. Agrega una pregunta activa al cuestionario del refugio autenticado.")
    public ResponseEntity<PreguntaResponse> crear(@AuthenticationPrincipal Jwt token,
                                                  @Valid @RequestBody PreguntaRequest req) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        PreguntaResponse creada = cuestionarioService.crear(refugioId, req);
        return ResponseEntity.created(URI.create("/api/v1/preguntas/" + creada.id())).body(creada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar pregunta (CU-12)",
            description = "Solo el refugio dueño de la pregunta (si no, 403). Responde 404 si no existe.")
    public PreguntaResponse editar(@PathVariable Long id,
                                   @AuthenticationPrincipal Jwt token,
                                   @Valid @RequestBody PreguntaRequest req) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        return cuestionarioService.editar(id, refugioId, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desactivar pregunta (CU-12)",
            description = "Solo el refugio dueño. Realiza una baja lógica para preservar respuestas históricas.")
    public void desactivar(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        cuestionarioService.desactivar(id, refugioId);
    }
}
