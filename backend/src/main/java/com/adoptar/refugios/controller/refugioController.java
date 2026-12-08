package com.adoptar.refugios.controller;
import com.adoptar.refugios.dto.refugioResponse;
import com.adoptar.refugios.service.refugioService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/refugios")

public class refugioController {
      private final refugioService refugioService;

    public refugioController(refugioService refugioService) {
        this.refugioService = refugioService;
    }

    // 1. Perfil público (CU-22): cualquiera puede ver a un refugio, sin cuenta (ver SecurityConfig)
    @GetMapping("/{id}")
    public ResponseEntity<refugioResponse> obtenerPerfilPublico(@PathVariable Long id) {
        var refugio = refugioService.obtenerPorId(id);
        return ResponseEntity.ok(new refugioResponse(refugio));
    }

    // 2. Panel del refugio (CU-23): el refugio logueado ve sus propios datos.
    // El id sale del token: es el "sub" (solo rol REFUGIO, ver SecurityConfig).
    @GetMapping("/mi-perfil")
    public ResponseEntity<refugioResponse> obtenerMiPerfil(@AuthenticationPrincipal Jwt token) {
        var refugio = refugioService.obtenerMiPerfil(Long.valueOf(token.getSubject()));
        return ResponseEntity.ok(new refugioResponse(refugio));
    }
}

