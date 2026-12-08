package com.adoptar.mascotas;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Ayudas para los tests del módulo: vaciar la base, crear refugios y adoptantes por la API,
 * iniciar sesión, publicar mascotas y armar el JSON de una mascota.
 */
class RefugiosDePrueba {

    static final String CLAVE = "clave-segura";

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;

    RefugiosDePrueba(MockMvc mvc, JdbcTemplate jdbc) {
        this.mvc = mvc;
        this.jdbc = jdbc;
    }

    /** Borra los usuarios y todo lo que cuelga de ellos: refugios, mascotas, fotos, etc. */
    static void vaciarBase(JdbcTemplate jdbc) {
        jdbc.execute("TRUNCATE usuarios RESTART IDENTITY CASCADE");
    }

    /** Registra un refugio por la API (nace PENDIENTE) e inicia sesión. Devuelve el token. */
    String refugioPendiente(String email, String cuit, String razonSocial) throws Exception {
        mvc.perform(post("/api/v1/auth/registro/refugio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s", "nombre": "%s", "razonSocial": "%s",
                                 "cuit": "%s", "provincia": "Buenos Aires", "localidad": "Quilmes"}
                                """.formatted(email, CLAVE, razonSocial, razonSocial, cuit)))
                .andExpect(status().isCreated());
        return token(email);
    }

    /** Como {@link #refugioPendiente}, pero además lo verifica, como lo haría un admin. */
    String refugioVerificado(String email, String cuit, String razonSocial) throws Exception {
        String token = refugioPendiente(email, cuit, razonSocial);
        jdbc.update("UPDATE refugios SET estado_verificacion = 'VERIFICADO' WHERE cuit = ?", cuit);
        return token;
    }

    /** Registra un adoptante por la API e inicia sesión. Devuelve el token. */
    String adoptante(String email) throws Exception {
        mvc.perform(post("/api/v1/auth/registro/adoptante")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s", "nombre": "Adoptante"}
                                """.formatted(email, CLAVE)))
                .andExpect(status().isCreated());
        return token(email);
    }

    String token(String email) throws Exception {
        String respuesta = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, CLAVE)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    /** Publica una mascota y devuelve su id. */
    long publicar(String token, String json) throws Exception {
        String respuesta = mvc.perform(post("/api/v1/mascotas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(respuesta, "$.id");
        return id.longValue();
    }

    void darDeBaja(String token, long id) throws Exception {
        mvc.perform(delete("/api/v1/mascotas/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());
    }

    static String bearer(String token) {
        return "Bearer " + token;
    }

    /** JSON de una mascota válida, sin ubicación propia (usa la del refugio). */
    static String mascota(String nombre, String especie, String tamanio, LocalDate fechaNac) {
        return mascota(nombre, especie, tamanio, fechaNac, null, null);
    }

    /** JSON de una mascota válida. La foto se arma con el nombre: "Lola Mora" → .../lola-mora.jpg */
    static String mascota(String nombre, String especie, String tamanio, LocalDate fechaNac,
                          String provincia, String localidad) {
        String fecha = fechaNac == null ? "null" : "\"" + fechaNac + "\"";
        String ubicacion = provincia == null ? ""
                : ", \"provincia\": \"%s\", \"localidad\": \"%s\"".formatted(provincia, localidad);
        String foto = nombre.toLowerCase(Locale.ROOT).replace(' ', '-');
        return """
                {"nombre": "%s", "especie": "%s", "raza": "Mestiza", "sexo": "HEMBRA", "tamanio": "%s",
                 "fechaNacAprox": %s, "castrado": true, "vacunado": true, "desparasitado": true,
                 "descripcion": "Muy cariñosa.", "fotos": ["https://example.com/%s.jpg"]%s}
                """.formatted(nombre, especie, tamanio, fecha, foto, ubicacion);
    }
}
