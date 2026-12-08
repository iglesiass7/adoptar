package com.adoptar.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad de la API: cada pedido se autentica con el token JWT que entrega el login
 * ({@code POST /api/v1/auth/login}), en el encabezado {@code Authorization: Bearer <token>}.
 * <p>
 * Acá van solo las reglas generales por ruta. Las reglas propias de cada módulo
 * ("solo un refugio VERIFICADO publica", "solo el dueño ve su solicitud") van en su service.
 * <p>
 * En un controller, el usuario logueado se obtiene con {@code @AuthenticationPrincipal Jwt jwt}:
 * {@code jwt.getSubject()} es su id y {@code jwt.getClaimAsString("rol")} su rol.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ErroresDeSeguridad errores) throws Exception {
        return http
                // API REST sin sesiones ni formularios HTML: CSRF no aplica
                .csrf(csrf -> csrf.disable())
                // Deja que el front (en otro dominio) llame a la API. Qué dominios: ver CorsConfig
                .cors(Customizer.withDefaults())
                // Cada request se autentica sola con su token: el servidor no guarda sesiones
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> rutas
                        // Públicas: registro y login, documentación, estado de la API y página de error
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/error").permitAll()
                        // El catálogo se puede mirar sin cuenta; publicar o editar mascotas requiere token
                        .requestMatchers(HttpMethod.GET, "/api/v1/mascotas/**").permitAll()
                        // Publicar, editar o dar de baja mascotas: solo refugios (que esté VERIFICADO lo controla el service)
                        .requestMatchers("/api/v1/mascotas/**").hasRole("REFUGIO")
                        // Perfil propio del refugio (CU-23): solo refugios. Tiene que ir antes que la regla
                        // pública de abajo, porque "/api/v1/refugios/*" también incluye "mi-perfil".
                        .requestMatchers(HttpMethod.GET, "/api/v1/refugios/mi-perfil").hasRole("REFUGIO")
                        // Perfil público de un refugio (CU-22): se puede ver sin cuenta
                        .requestMatchers(HttpMethod.GET, "/api/v1/refugios/*").permitAll()
                        // Administración: solo ADMIN
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        // El perfil de adoptante (CU-04) es solo para adoptantes
                        .requestMatchers("/api/v1/usuarios/yo/perfil").hasRole("ADOPTANTE")
                        // Todo lo demás: cualquier usuario logueado
                        .anyRequest().authenticated())
                .oauth2ResourceServer(recurso -> recurso
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolDelToken()))
                        .authenticationEntryPoint(errores)
                        .accessDeniedHandler(errores))
                // Los 401 y 403 salen en formato ProblemDetail, como el resto de los errores
                .exceptionHandling(excepciones -> excepciones
                        .authenticationEntryPoint(errores)
                        .accessDeniedHandler(errores))
                .build();
    }

    /** Toma el claim "rol" del token (ADOPTANTE, REFUGIO o ADMIN) para usarlo en hasRole(...). */
    private static JwtAuthenticationConverter rolDelToken() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("rol");
        roles.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(roles);
        return conversor;
    }
}
