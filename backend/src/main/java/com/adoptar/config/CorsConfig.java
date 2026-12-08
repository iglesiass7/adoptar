package com.adoptar.config;

import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * CORS: qué páginas web pueden llamar a la API desde el navegador.
 * <p>
 * En desarrollo no hace falta: Vite redirige /api al backend y el navegador ve un solo origen.
 * En producción el front vive en otro dominio (por ejemplo {@code https://adoptar.onrender.com}),
 * así que hay que listarlo en la variable de entorno {@code CORS_ORIGENES} (separados por coma).
 * Cualquier otra página recibe 403 y el navegador no le deja leer la respuesta.
 * <p>
 * SecurityConfig lo activa con {@code .cors(...)}: Spring busca este bean por su nombre.
 */
@Configuration
public class CorsConfig {

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${adoptar.cors.origenes}") List<String> origenes) {
        CorsConfiguration config = new CorsConfiguration();
        // El navegador manda el origen sin barra final: "https://x.com/" no coincidiría nunca
        config.setAllowedOrigins(origenes.stream()
                .map(String::strip)
                .filter(origen -> !origen.isEmpty())
                .map(origen -> origen.endsWith("/") ? origen.substring(0, origen.length() - 1) : origen)
                .toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        // El token viaja en Authorization (no usamos cookies, por eso no hace falta allowCredentials)
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        // Para que el front pueda leer el Location que devuelve un POST que crea algo
        config.setExposedHeaders(List.of("Location"));
        // El navegador recuerda el permiso una hora y no repite la consulta previa en cada pedido
        config.setMaxAge(Duration.ofHours(1));

        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", config);
        return fuente;
    }
}
