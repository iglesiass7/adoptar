package com.adoptar.solicitudes;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.adoptar.solicitudes.dominio.TipoPregunta;
import com.adoptar.usuarios.dominio.TipoVivienda;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Ayudas para los tests de integración del módulo M3: vaciar la base, crear cuentas (refugios,
 * adoptantes con/sin perfil o menores, admin), publicar mascotas, armar cuestionarios y enviar solicitudes.
 */
class SolicitudesDePrueba {

    static final String CLAVE = "clave-segura";

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;

    SolicitudesDePrueba(MockMvc mvc, JdbcTemplate jdbc) {
        this.mvc = mvc;
        this.jdbc = jdbc;
    }

    /** Borra los usuarios y todo lo que cuelga de ellos (refugios, adoptantes, mascotas, solicitudes, etc.). */
    static void vaciarBase(JdbcTemplate jdbc) {
        jdbc.execute("TRUNCATE usuarios RESTART IDENTITY CASCADE");
    }

    /** Registra un refugio por la API y lo deja VERIFICADO en la base. Devuelve su token. */
    String refugioVerificado(String email, String cuit, String razonSocial) throws Exception {
        mvc.perform(post("/api/v1/auth/registro/refugio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s", "nombre": "%s", "razonSocial": "%s",
                                 "cuit": "%s", "provincia": "Buenos Aires", "localidad": "Quilmes"}
                                """.formatted(email, CLAVE, razonSocial, razonSocial, cuit)))
                .andExpect(status().isCreated());
        jdbc.update("UPDATE refugios SET estado_verificacion = 'VERIFICADO' WHERE cuit = ?", cuit);
        return token(email);
    }

    /** Registra un adoptante sin perfil completo. Devuelve su token. */
    String adoptanteSinPerfil(String email) throws Exception {
        mvc.perform(post("/api/v1/auth/registro/adoptante")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s", "nombre": "Adoptante"}
                                """.formatted(email, CLAVE)))
                .andExpect(status().isCreated());
        return token(email);
    }

    /** Registra un adoptante mayor de edad y completa su perfil. Devuelve su token. */
    String adoptanteConPerfil(String email) throws Exception {
        return adoptanteConPerfil(email, LocalDate.now().minusYears(28),
                "Buenos Aires", "Quilmes", TipoVivienda.CASA, true, false);
    }

    /** Registra un adoptante menor de 18 años con perfil completo. Devuelve su token. */
    String adoptanteMenorDeEdad(String email) throws Exception {
        return adoptanteConPerfil(email, LocalDate.now().minusYears(17),
                "Buenos Aires", "Quilmes", TipoVivienda.CASA, true, false);
    }

    /** Registra un adoptante y completa su perfil con los datos indicados. Devuelve su token. */
    String adoptanteConPerfil(String email, LocalDate fechaNacimiento, String provincia, String localidad,
                              TipoVivienda tipoVivienda, boolean tienePatio, boolean otrasMascotas) throws Exception {
        String tok = adoptanteSinPerfil(email);
        mvc.perform(put("/api/v1/usuarios/yo/perfil")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tok))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fechaNacimiento": "%s", "provincia": "%s", "localidad": "%s",
                                 "tipoVivienda": "%s", "tienePatio": %s, "otrasMascotas": %s}
                                """.formatted(fechaNacimiento, provincia, localidad,
                                        tipoVivienda.name(), tienePatio, otrasMascotas)))
                .andExpect(status().isOk());
        return tok;
    }

    /** Crea una cuenta con rol ADMIN (registrada como adoptante y promovida en BD). Devuelve su token. */
    String admin(String email) throws Exception {
        adoptanteSinPerfil(email);
        jdbc.update("UPDATE usuarios SET rol = 'ADMIN' WHERE email = ?", email);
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

    long idDe(String email) {
        return jdbc.queryForObject("SELECT id FROM usuarios WHERE email = ?", Long.class, email);
    }

    /** Publica una mascota disponible y devuelve su id. */
    long publicarMascota(String tokenRefugio, String nombre) throws Exception {
        return publicarMascota(tokenRefugio, nombre, "PERRO", "MEDIANO");
    }

    /** Publica una mascota con los datos indicados y devuelve su id. */
    long publicarMascota(String tokenRefugio, String nombre, String especie, String tamanio) throws Exception {
        String foto = nombre.toLowerCase(Locale.ROOT).replace(' ', '-');
        String json = """
                {"nombre": "%s", "especie": "%s", "raza": "Mestiza", "sexo": "HEMBRA", "tamanio": "%s",
                 "fechaNacAprox": null, "castrado": true, "vacunado": true, "desparasitado": true,
                 "descripcion": "Muy cariñosa.", "fotos": ["https://example.com/%s.jpg"]}
                """.formatted(nombre, especie, tamanio, foto);
        String respuesta = mvc.perform(post("/api/v1/mascotas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenRefugio))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(respuesta, "$.id");
        return id.longValue();
    }

    void darDeBajaMascota(String tokenRefugio, long mascotaId) throws Exception {
        mvc.perform(delete("/api/v1/mascotas/{id}", mascotaId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenRefugio)))
                .andExpect(status().isNoContent());
    }

    /** Crea una pregunta en el cuestionario del refugio autenticado y devuelve su id. */
    long crearPregunta(String tokenRefugio, String texto, TipoPregunta tipo,
                       boolean obligatoria, short orden) throws Exception {
        String respuesta = mvc.perform(post("/api/v1/preguntas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenRefugio))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"texto": "%s", "tipo": "%s", "obligatoria": %s, "orden": %d}
                                """.formatted(texto, tipo.name(), obligatoria, orden)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(respuesta, "$.id");
        return id.longValue();
    }

    /** Envía una solicitud sin respuestas (útil cuando el refugio no tiene preguntas obligatorias) y devuelve su id. */
    long crearSolicitud(String tokenAdoptante, long mascotaId) throws Exception {
        return crearSolicitud(tokenAdoptante, mascotaId, List.of());
    }

    /** Envía una solicitud con respuestas dadas como pares JSON ya armados o mediante {@link RespuestaDato}. */
    long crearSolicitud(String tokenAdoptante, long mascotaId, List<RespuestaDato> respuestas) throws Exception {
        String respuesta = mvc.perform(post("/api/v1/solicitudes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenAdoptante))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonSolicitud(mascotaId, respuestas)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(respuesta, "$.id");
        return id.longValue();
    }

    static String jsonSolicitud(long mascotaId, List<RespuestaDato> respuestas) {
        String items = respuestas.stream()
                .map(r -> "{\"preguntaId\": %d, \"valor\": \"%s\"}".formatted(r.preguntaId(), r.valor()))
                .collect(Collectors.joining(", "));
        return """
                {"mascotaId": %d, "respuestas": [%s]}
                """.formatted(mascotaId, items);
    }

    static String bearer(String token) {
        return "Bearer " + token;
    }

    record RespuestaDato(long preguntaId, String valor) {
    }
}
