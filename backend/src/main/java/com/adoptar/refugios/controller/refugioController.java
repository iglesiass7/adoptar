package com.adoptar.refugios.controller;
import com.adoptar.refugios.dto.refugioResponse;
import com.adoptar.refugios.service.refugioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/refugios")

public class refugioController {
      private final refugioService refugioService;

    public refugioController(refugioService refugioService) {
        this.refugioService = refugioService;
    }

    // 1. Perfil público: cualquiera puede ver a un refugio
    @GetMapping("/{id}")
    public ResponseEntity<refugioResponse> obtenerPerfilPublico(@PathVariable Long id) {
        var refugio = refugioService.obtenerPorId(id);
        return ResponseEntity.ok(new refugioResponse(refugio));
    }

    // 2. Panel del refugio: el refugio ve sus propios datos
    @GetMapping("/mi-perfil")
    public ResponseEntity<refugioResponse> obtenerMiPerfil() {
        // TODO: Cuando M1 termine la seguridad, esto se reemplaza por el usuario logueado.
        // Por ahora, forzamos el ID 2 (que según el demo es refugio.sur@adoptar.test)
        Long usuarioIdFake = 2L; 
        
        var refugio = refugioService.obtenerMiPerfil(usuarioIdFake);
        return ResponseEntity.ok(new refugioResponse(refugio));
    }
}

