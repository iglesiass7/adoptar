package com.adoptar.refugios;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.adoptar.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * CU-22 a CU-24 · Perfil público, perfil propio y verificación de refugios, con foco en quién
 * puede hacer cada cosa.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RefugiosTests {

    static final String CLAVE = "clave-segura";
    static final String ADMIN = "/api/v1/admin/refugios";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    /** Tokens: dos refugios recién registrados (PENDIENTE), una adoptante y el admin. */
    String sur;
    String norte;
    String carla;
    String admin;
    long surId;
    long norteId;

    @BeforeEach
    void preparar() throws Exception {
        jdbc.execute("TRUNCATE usuarios RESTART IDENTITY CASCADE");
        sur = refugio("sur@refugio.org", "30-71234567-1", "Refugio Sur");
        norte = refugio("norte@refugio.org", "30-33333333-3", "Refugio Norte");
        surId = idDe("sur@refugio.org");
        norteId = idDe("norte@refugio.org");
        carla = adoptante("carla@mail.com");
        adoptante("admin@adoptar.org");
        jdbc.update("UPDATE usuarios SET rol = 'ADMIN' WHERE email = ?", "admin@adoptar.org");
        admin = token("admin@adoptar.org");
    }

    @Test
    void soloElAdminVerificaRefugios() throws Exception {
        // Ni un adoptante ni el propio refugio pueden verificarse
        verificar(carla, surId).andExpect(status().isForbidden());
        verificar(sur, surId).andExpect(status().isForbidden());
        perfilPublico(surId).andExpect(jsonPath("$.estadoVerificacion").value("PENDIENTE"));

        verificar(admin, surId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoVerificacion").value("VERIFICADO"));
    }

    @Test
    void soloElAdminRechazaRefugios() throws Exception {
        mvc.perform(patch(ADMIN + "/{id}/rechazar", norteId).header(HttpHeaders.AUTHORIZATION, bearer(sur)))
                .andExpect(status().isForbidden());

        mvc.perform(patch(ADMIN + "/{id}/rechazar", norteId).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoVerificacion").value("RECHAZADO"));
    }

    @Test
    void laListaDePendientesEsSoloParaElAdmin() throws Exception {
        verificar(admin, surId).andExpect(status().isOk());

        mvc.perform(get(ADMIN + "/pendientes").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].razonSocial").value("Refugio Norte"));
        mvc.perform(get(ADMIN + "/pendientes").header(HttpHeaders.AUTHORIZATION, bearer(norte)))
                .andExpect(status().isForbidden());
        mvc.perform(get(ADMIN + "/pendientes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void verificarUnRefugioQueNoExisteDa404() throws Exception {
        verificar(admin, 999_999L).andExpect(status().isNotFound());
    }

    @Test
    void elPerfilPublicoSeVeSinCuenta() throws Exception {
        perfilPublico(surId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.razonSocial").value("Refugio Sur"))
                .andExpect(jsonPath("$.provincia").value("Buenos Aires"));
        perfilPublico(999_999L).andExpect(status().isNotFound());
    }

    @Test
    void miPerfilEsElDelRefugioLogueado() throws Exception {
        miPerfil(sur).andExpect(status().isOk()).andExpect(jsonPath("$.razonSocial").value("Refugio Sur"));
        miPerfil(norte).andExpect(status().isOk()).andExpect(jsonPath("$.razonSocial").value("Refugio Norte"));

        miPerfil(carla).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/refugios/mi-perfil")).andExpect(status().isUnauthorized());
    }

    // ----- Ayudas -----

    private ResultActions verificar(String token, long refugioId) throws Exception {
        return mvc.perform(patch(ADMIN + "/{id}/verificar", refugioId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    private ResultActions perfilPublico(long refugioId) throws Exception {
        return mvc.perform(get("/api/v1/refugios/{id}", refugioId));
    }

    private ResultActions miPerfil(String token) throws Exception {
        return mvc.perform(get("/api/v1/refugios/mi-perfil").header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    /** Registra un refugio por la API (nace PENDIENTE) e inicia sesión. Devuelve el token. */
    private String refugio(String email, String cuit, String razonSocial) throws Exception {
        mvc.perform(post("/api/v1/auth/registro/refugio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s", "nombre": "%s", "razonSocial": "%s",
                                 "cuit": "%s", "provincia": "Buenos Aires", "localidad": "Quilmes"}
                                """.formatted(email, CLAVE, razonSocial, razonSocial, cuit)))
                .andExpect(status().isCreated());
        return token(email);
    }

    /** Registra un adoptante por la API e inicia sesión. Devuelve el token. */
    private String adoptante(String email) throws Exception {
        mvc.perform(post("/api/v1/auth/registro/adoptante")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s", "nombre": "Adoptante"}
                                """.formatted(email, CLAVE)))
                .andExpect(status().isCreated());
        return token(email);
    }

    private String token(String email) throws Exception {
        String respuesta = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, CLAVE)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    private long idDe(String email) {
        return jdbc.queryForObject("SELECT id FROM usuarios WHERE email = ?", Long.class, email);
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
