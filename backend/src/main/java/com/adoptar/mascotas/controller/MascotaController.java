package com.adoptar.mascotas.controller;

import com.adoptar.mascotas.dominio.Especie;
import com.adoptar.mascotas.dominio.Sexo;
import com.adoptar.mascotas.dominio.Tamanio;
import com.adoptar.mascotas.dto.DatosMascotaRequest;
import com.adoptar.mascotas.dto.FiltroMascotas;
import com.adoptar.mascotas.dto.MascotaFichaResponse;
import com.adoptar.mascotas.dto.MascotaResumenResponse;
import com.adoptar.mascotas.service.MascotaService;
import com.adoptar.usuarios.dto.Pagina;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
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
 * Catálogo de mascotas. Ver y buscar es público; publicar, editar y dar de baja es solo para
 * refugios (ver SecurityConfig). Que el refugio esté verificado lo controla el service.
 */
@RestController
@RequestMapping("/api/v1/mascotas")
@Tag(name = "Mascotas", description = "Catálogo: ver y buscar es público; publicar, editar y dar de baja, solo refugios")
public class MascotaController {

    private final MascotaService mascotaService;

    public MascotaController(MascotaService mascotaService) {
        this.mascotaService = mascotaService;
    }

    @GetMapping
    @Operation(summary = "Buscar mascotas (CU-07)",
            description = "Público. Todos los filtros son opcionales y se combinan. Por defecto muestra solo las "
                    + "DISPONIBLES; con soloDisponibles=false muestra todas. Paginado (pagina empieza en 0, "
                    + "porPagina máximo 100), las más nuevas primero.")
    public Pagina<MascotaResumenResponse> buscar(@RequestParam(required = false) Especie especie,
                                                 @RequestParam(required = false) Tamanio tamanio,
                                                 @RequestParam(required = false) Sexo sexo,
                                                 @RequestParam(required = false) String provincia,
                                                 @RequestParam(required = false) Integer edadMaxAnios,
                                                 @RequestParam(required = false) Long refugioId,
                                                 @RequestParam(defaultValue = "true") boolean soloDisponibles,
                                                 @RequestParam(defaultValue = "0") int pagina,
                                                 @RequestParam(defaultValue = "20") int porPagina) {
        FiltroMascotas filtro = new FiltroMascotas(especie, tamanio, sexo, provincia, edadMaxAnios, refugioId,
                soloDisponibles);
        return mascotaService.buscar(filtro, pagina, porPagina);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver la ficha de una mascota (CU-08)", description = "Público. Responde 404 si no existe.")
    public MascotaFichaResponse verFicha(@PathVariable Long id) {
        return mascotaService.obtenerFicha(id);
    }

    @PostMapping
    @Operation(summary = "Publicar una mascota (CU-06)",
            description = "Solo refugios. Nace DISPONIBLE. Responde 409 si el refugio todavía no fue verificado "
                    + "(regla 11) y 400 si falta la foto o algún dato de salud (regla 13).")
    public ResponseEntity<MascotaFichaResponse> publicar(@AuthenticationPrincipal Jwt token,
                                                         @Valid @RequestBody DatosMascotaRequest datos) {
        MascotaFichaResponse publicada = mascotaService.publicar(Long.valueOf(token.getSubject()), datos);
        return ResponseEntity.created(URI.create("/api/v1/mascotas/" + publicada.id())).body(publicada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar una mascota (CU-09)",
            description = "Solo el refugio que la publicó (si no, 403). Reemplaza todos los datos, fotos incluidas. "
                    + "El estado no se cambia desde acá.")
    public MascotaFichaResponse editar(@PathVariable Long id, @AuthenticationPrincipal Jwt token,
                                       @Valid @RequestBody DatosMascotaRequest datos) {
        return mascotaService.editar(id, Long.valueOf(token.getSubject()), datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Dar de baja una mascota (CU-10)",
            description = "Solo el refugio que la publicó. No se borra: pasa a NO_DISPONIBLE y sale del catálogo. "
                    + "Responde 409 si la mascota ya fue adoptada.")
    public void darDeBaja(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        mascotaService.darDeBaja(id, Long.valueOf(token.getSubject()));
    }
}
