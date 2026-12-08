package com.adoptar.solicitudes;

import static com.adoptar.solicitudes.SolicitudesDePrueba.bearer;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.adoptar.TestcontainersConfiguration;
import com.adoptar.solicitudes.dominio.TipoPregunta;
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
 * CU-12 · Gestión del cuestionario personalizado de cada refugio: crear, listar, editar,
 * desactivar (baja lógica) y control de permisos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class CuestionarioTests {

    static final String URL = "/api/v1/preguntas";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    SolicitudesDePrueba ayuda;

    String sur;
    long surId;
    String norte;
    String adoptante;

    @BeforeEach
    void preparar() throws Exception {
        SolicitudesDePrueba.vaciarBase(jdbc);
        ayuda = new SolicitudesDePrueba(mvc, jdbc);
        sur = ayuda.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");
        surId = ayuda.idDe("sur@refugio.org");
        norte = ayuda.refugioVerificado("norte@refugio.org", "30-33333333-3", "Refugio Norte");
        adoptante = ayuda.adoptanteConPerfil("ana@mail.com");
    }

    @Test
    void refugioCreaYListaPreguntasOrdenadas() throws Exception {
        crear(sur, "¿Cuántas horas pasa solo?", TipoPregunta.NUMERO, false, 2)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.refugioId").value(surId))
                .andExpect(jsonPath("$.texto").value("¿Cuántas horas pasa solo?"))
                .andExpect(jsonPath("$.tipo").value("NUMERO"))
                .andExpect(jsonPath("$.obligatoria").value(false))
                .andExpect(jsonPath("$.orden").value(2))
                .andExpect(jsonPath("$.activa").value(true));

        crear(sur, "¿Tenés experiencia con mascotas?", TipoPregunta.SI_NO, true, 1)
                .andExpect(status().isCreated());

        // Se listan activas por refugioId ordenadas por orden ascendente
        mvc.perform(get(URL)
                        .param("refugioId", String.valueOf(surId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(adoptante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].orden").value(1))
                .andExpect(jsonPath("$[0].texto").value("¿Tenés experiencia con mascotas?"))
                .andExpect(jsonPath("$[1].orden").value(2));
    }

    @Test
    void refugioEditaYDesactivaSuPreguntaConBajaLogica() throws Exception {
        long p1 = ayuda.crearPregunta(sur, "¿Tenés balcón?", TipoPregunta.SI_NO, true, (short) 1);
        long p2 = ayuda.crearPregunta(sur, "Motivo de adopción", TipoPregunta.TEXTO, false, (short) 2);

        // Editar p1
        editar(sur, p1, "¿Tenés balcón con red?", TipoPregunta.SI_NO, true, 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(p1))
                .andExpect(jsonPath("$.texto").value("¿Tenés balcón con red?"))
                .andExpect(jsonPath("$.activa").value(true));

        // Desactivar p2 -> 204
        desactivar(sur, p2).andExpect(status().isNoContent());

        // Desaparece de activas y de mias?incluirInactivas=false
        mvc.perform(get(URL)
                        .param("refugioId", String.valueOf(surId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(adoptante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(p1));

        mvc.perform(get(URL + "/mias")
                        .param("incluirInactivas", "false")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(p1));

        // Sigue apareciendo en mias?incluirInactivas=true con activa=false
        mvc.perform(get(URL + "/mias")
                        .param("incluirInactivas", "true")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].id").value(p2))
                .andExpect(jsonPath("$[1].activa").value(false));
    }

    @Test
    void adoptanteNoPuedeCrearEditarDesactivarNiListarMias() throws Exception {
        long p1 = ayuda.crearPregunta(sur, "¿Tenés patio?", TipoPregunta.SI_NO, true, (short) 1);

        crear(adoptante, "Intento", TipoPregunta.TEXTO, true, 1)
                .andExpect(status().isForbidden());
        editar(adoptante, p1, "Editada", TipoPregunta.TEXTO, false, 1)
                .andExpect(status().isForbidden());
        desactivar(adoptante, p1)
                .andExpect(status().isForbidden());
        mvc.perform(get(URL + "/mias").header(HttpHeaders.AUTHORIZATION, bearer(adoptante)))
                .andExpect(status().isForbidden());
    }

    @Test
    void otroRefugioNoPuedeEditarNiDesactivarPreguntaAjena() throws Exception {
        long p1 = ayuda.crearPregunta(sur, "¿Tenés patio?", TipoPregunta.SI_NO, true, (short) 1);

        editar(norte, p1, "Hackeada", TipoPregunta.TEXTO, false, 1)
                .andExpect(status().isForbidden());
        desactivar(norte, p1)
                .andExpect(status().isForbidden());
    }

    @Test
    void listarActivasDeRefugioInexistenteResponde404() throws Exception {
        mvc.perform(get(URL)
                        .param("refugioId", "99999")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adoptante)))
                .andExpect(status().isNotFound());
    }

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(get(URL).param("refugioId", String.valueOf(surId)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\": \"Hola\", \"tipo\": \"TEXTO\", \"obligatoria\": true, \"orden\": 1}"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions crear(String token, String texto, TipoPregunta tipo,
                                boolean obligatoria, int orden) throws Exception {
        return mvc.perform(post(URL)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"texto": "%s", "tipo": "%s", "obligatoria": %s, "orden": %d}
                        """.formatted(texto, tipo.name(), obligatoria, orden)));
    }

    private ResultActions editar(String token, long id, String texto, TipoPregunta tipo,
                                 boolean obligatoria, int orden) throws Exception {
        return mvc.perform(put(URL + "/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"texto": "%s", "tipo": "%s", "obligatoria": %s, "orden": %d}
                        """.formatted(texto, tipo.name(), obligatoria, orden)));
    }

    private ResultActions desactivar(String token, long id) throws Exception {
        return mvc.perform(delete(URL + "/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }
}
