package com.adoptar.refugios.controller;

import com.adoptar.refugios.dto.refugioResponse;
import com.adoptar.refugios.service.refugioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Bajo /api/v1/admin/**: SecurityConfig deja entrar solo al rol ADMIN.
// (Con /api/admin/... no entraba en esa regla y cualquier usuario logueado podía verificar refugios.)
@RestController
@RequestMapping("/api/v1/admin/refugios")
public class adminRefugioController {

    private final refugioService refugioService;

    public adminRefugioController(refugioService refugioService) {
        this.refugioService = refugioService;
    }

    // 3. Ver la lista de refugios pendientes
    @GetMapping("/pendientes")
    public ResponseEntity<List<refugioResponse>> listarPendientes() {
        var pendientes = refugioService.obtenerPendientes()
                .stream()
                .map(refugioResponse::new)
                .toList();
        return ResponseEntity.ok(pendientes);
    }

    // 4. Verificar un refugio
    @PatchMapping("/{id}/verificar")
    public ResponseEntity<refugioResponse> verificar(@PathVariable Long id) {
        var refugioVerificado = refugioService.verificarRefugio(id);
        return ResponseEntity.ok(new refugioResponse(refugioVerificado));
    }

    // 5. Rechazar un refugio
    @PatchMapping("/{id}/rechazar")
    public ResponseEntity<refugioResponse> rechazar(@PathVariable Long id) {
        var refugioRechazado = refugioService.rechazarRefugio(id);
        return ResponseEntity.ok(new refugioResponse(refugioRechazado));
    }
}