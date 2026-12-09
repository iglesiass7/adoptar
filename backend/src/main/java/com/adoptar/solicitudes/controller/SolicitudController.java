package com.adoptar.solicitudes.controller;

import com.adoptar.solicitudes.dominio.EstadoSolicitud;
import com.adoptar.solicitudes.dto.AgendarEntrevistaRequest;
import com.adoptar.solicitudes.dto.CrearSolicitudRequest;
import com.adoptar.solicitudes.dto.RechazarSolicitudRequest;
import com.adoptar.solicitudes.dto.RegistrarEntregaRequest;
import com.adoptar.solicitudes.dto.ResultadoEntrevistaRequest;
import com.adoptar.solicitudes.dto.SolicitudDetalleResponse;
import com.adoptar.solicitudes.dto.SolicitudResumenResponse;
import com.adoptar.solicitudes.service.SolicitudService;
import com.adoptar.usuarios.dto.Pagina;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ciclo de vida completo de solicitudes de adopción (CU-13 a CU-20).
 */
@RestController
@RequestMapping("/api/v1/solicitudes")
@Tag(name = "Solicitudes", description = "Envío, consulta, evaluación, entrevistas, decisiones y entrega de adopciones")
public class SolicitudController {

    private final SolicitudService solicitudService;

    public SolicitudController(SolicitudService solicitudService) {
        this.solicitudService = solicitudService;
    }

    @PostMapping
    @Operation(summary = "Enviar solicitud de adopción (CU-13)",
            description = "Solo adoptantes con perfil completo y mayores de 18 años. "
                    + "Valida mascota disponible, no duplicidad, límite de 3 activas y respuestas del cuestionario.")
    public ResponseEntity<SolicitudDetalleResponse> crear(@AuthenticationPrincipal Jwt token,
                                                          @Valid @RequestBody CrearSolicitudRequest req) {
        Long adoptanteId = ControlRol.exigirRol(token, "ADOPTANTE");
        SolicitudDetalleResponse creada = solicitudService.crear(adoptanteId, req);
        return ResponseEntity.created(URI.create("/api/v1/solicitudes/" + creada.id())).body(creada);
    }

    @GetMapping("/mias")
    @Operation(summary = "Listar mis solicitudes (CU-14)",
            description = "Solo adoptantes. Paginado (pagina empieza en 0, porPagina máximo 100), las más nuevas primero.")
    public Pagina<SolicitudResumenResponse> listarMias(@AuthenticationPrincipal Jwt token,
                                                       @RequestParam(required = false) EstadoSolicitud estado,
                                                       @RequestParam(defaultValue = "0") int pagina,
                                                       @RequestParam(defaultValue = "20") int porPagina) {
        Long adoptanteId = ControlRol.exigirRol(token, "ADOPTANTE");
        return solicitudService.listarMias(adoptanteId, estado, pagina, porPagina);
    }

    @GetMapping("/recibidas")
    @Operation(summary = "Listar solicitudes recibidas (CU-23)",
            description = "Solo refugios. Permite filtrar por estado y por mascotaId propia (403 si es de otro refugio). "
                    + "Paginado (pagina empieza en 0, porPagina máximo 100), las más nuevas primero.")
    public Pagina<SolicitudResumenResponse> listarRecibidas(@AuthenticationPrincipal Jwt token,
                                                            @RequestParam(required = false) EstadoSolicitud estado,
                                                            @RequestParam(required = false) Long mascotaId,
                                                            @RequestParam(defaultValue = "0") int pagina,
                                                            @RequestParam(defaultValue = "20") int porPagina) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        return solicitudService.listarRecibidas(refugioId, estado, mascotaId, pagina, porPagina);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver detalle de una solicitud (CU-14 y CU-23)",
            description = "Solo el adoptante dueño, el refugio de la mascota o ADMIN (si no, 403). Responde 404 si no existe.")
    public SolicitudDetalleResponse obtenerDetalle(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        return solicitudService.obtenerDetalle(id, ControlRol.usuarioId(token), ControlRol.rol(token));
    }

    @PostMapping("/{id}/revisar")
    @Operation(summary = "Tomar solicitud en revisión (CU-16)",
            description = "Solo el refugio dueño. Pasa de ENVIADA a EN_REVISION.")
    public SolicitudDetalleResponse tomarEnRevision(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        return solicitudService.tomarEnRevision(id, refugioId);
    }

    @PostMapping("/{id}/entrevista")
    @Operation(summary = "Agendar entrevista (CU-17)",
            description = "Solo el refugio dueño. Pasa la solicitud de EN_REVISION a ENTREVISTA y registra fecha y modalidad.")
    public SolicitudDetalleResponse agendarEntrevista(@PathVariable Long id,
                                                      @AuthenticationPrincipal Jwt token,
                                                      @Valid @RequestBody AgendarEntrevistaRequest req) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        return solicitudService.agendarEntrevista(id, refugioId, req);
    }

    @PutMapping("/{id}/entrevista")
    @Operation(summary = "Registrar resultado de entrevista (CU-17)",
            description = "Solo el refugio dueño. Guarda el resultado (FAVORABLE / DESFAVORABLE) y notas opcionales.")
    public SolicitudDetalleResponse registrarResultadoEntrevista(@PathVariable Long id,
                                                                 @AuthenticationPrincipal Jwt token,
                                                                 @Valid @RequestBody ResultadoEntrevistaRequest req) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        return solicitudService.registrarResultadoEntrevista(id, refugioId, req);
    }

    @PostMapping("/{id}/aprobar")
    @Operation(summary = "Aprobar solicitud (CU-18)",
            description = "Solo el refugio dueño. Reserva la mascota y rechaza automáticamente las demás solicitudes activas de la misma mascota.")
    public SolicitudDetalleResponse aprobar(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        return solicitudService.aprobar(id, refugioId);
    }

    @PostMapping("/{id}/rechazar")
    @Operation(summary = "Rechazar solicitud (CU-19)",
            description = "Solo el refugio dueño. Exige indicar un motivo no vacío.")
    public SolicitudDetalleResponse rechazar(@PathVariable Long id,
                                             @AuthenticationPrincipal Jwt token,
                                             @Valid @RequestBody RechazarSolicitudRequest req) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        return solicitudService.rechazar(id, refugioId, req);
    }

    @PostMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar solicitud (CU-15)",
            description = "El adoptante puede cancelar cualquiera de sus solicitudes activas; el refugio solo si está APROBADA. "
                    + "Si estaba APROBADA, libera la mascota a DISPONIBLE.")
    public SolicitudDetalleResponse cancelar(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        Long usuarioId = ControlRol.exigirRol(token, "ADOPTANTE", "REFUGIO");
        return solicitudService.cancelar(id, usuarioId, ControlRol.rol(token));
    }

    @PostMapping("/{id}/entregar")
    @Operation(summary = "Registrar entrega de mascota (CU-20)",
            description = "Solo el refugio dueño. Completa la solicitud APROBADA, marca la mascota como ADOPTADA y registra la adopción.")
    public SolicitudDetalleResponse registrarEntrega(@PathVariable Long id,
                                                     @AuthenticationPrincipal Jwt token,
                                                     @Valid @RequestBody RegistrarEntregaRequest req) {
        Long refugioId = ControlRol.exigirRol(token, "REFUGIO");
        return solicitudService.registrarEntrega(id, refugioId, req);
    }
}
