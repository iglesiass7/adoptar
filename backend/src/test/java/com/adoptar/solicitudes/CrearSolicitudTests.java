package com.adoptar.solicitudes;

import static com.adoptar.solicitudes.SolicitudesDePrueba.bearer;
import static com.adoptar.solicitudes.SolicitudesDePrueba.jsonSolicitud;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.adoptar.TestcontainersConfiguration;
import com.adoptar.solicitudes.SolicitudesDePrueba.RespuestaDato;
import com.adoptar.solicitudes.dominio.TipoPregunta;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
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
 * CU-13 · Creación de solicitudes de adopción y validación de reglas de negocio 1, 2, 3, 4 y 5 (cuestionario).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class CrearSolicitudTests {

    static final String URL = "/api/v1/solicitudes";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    SolicitudesDePrueba ayuda;

    String sur;
    long surId;
    String norte;
    String adoptante;
    long adoptanteId;
    long lola;

    @BeforeEach
    void preparar() throws Exception {
        SolicitudesDePrueba.vaciarBase(jdbc);
        ayuda = new SolicitudesDePrueba(mvc, jdbc);
        sur = ayuda.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");
        surId = ayuda.idDe("sur@refugio.org");
        norte = ayuda.refugioVerificado("norte@refugio.org", "30-33333333-3", "Refugio Norte");
        adoptante = ayuda.adoptanteConPerfil("ana@mail.com");
        adoptanteId = ayuda.idDe("ana@mail.com");
        lola = ayuda.publicarMascota(sur, "Lola");
    }

    @Test
    void creaSolicitudExitosaConRespuestasYCalculaCompatibilidad() throws Exception {
        long pTexto = ayuda.crearPregunta(sur, "¿Por qué querés adoptar?", TipoPregunta.TEXTO, true, (short) 1);
        long pSiNo = ayuda.crearPregunta(sur, "¿Tenés patio?", TipoPregunta.SI_NO, true, (short) 2);
        long pNumero = ayuda.crearPregunta(sur, "¿Cuántas horas queda sola?", TipoPregunta.NUMERO, true, (short) 3);

        String cuerpo = enviar(adoptante, lola, List.of(
                new RespuestaDato(pTexto, "Tengo tiempo y amor"),
                new RespuestaDato(pSiNo, "SI"),
                new RespuestaDato(pNumero, "3")
        ))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mascotaId").value(lola))
                .andExpect(jsonPath("$.nombreMascota").value("Lola"))
                .andExpect(jsonPath("$.refugioId").value(surId))
                .andExpect(jsonPath("$.adoptanteId").value(adoptanteId))
                .andExpect(jsonPath("$.estado").value("ENVIADA"))
                .andExpect(jsonPath("$.respuestas", hasSize(3)))
                .andExpect(jsonPath("$.respuestas[0].valor").value("Tengo tiempo y amor"))
                .andExpect(jsonPath("$.compatibilidad.porcentaje").value(100))
                .andExpect(jsonPath("$.compatibilidad.criterios", hasSize(3)))
                .andReturn().getResponse().getContentAsString();

        long solicitudId = ((Number) JsonPath.read(cuerpo, "$.id")).longValue();

        mvc.perform(get(URL + "/{id}", solicitudId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adoptante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(solicitudId))
                .andExpect(jsonPath("$.compatibilidad.porcentaje").value(100))
                .andExpect(jsonPath("$.respuestas", hasSize(3)));
    }

    @Test
    void regla1RechazaSiMascotaEstaReservadaODadaDeBaja() throws Exception {
        // Reservada en BD
        long toby = ayuda.publicarMascota(sur, "Toby");
        jdbc.update("UPDATE mascotas SET estado = 'RESERVADA' WHERE id = ?", toby);

        enviar(adoptante, toby, List.of())
                .andExpect(status().isConflict());

        // Dada de baja vía API
        ayuda.darDeBajaMascota(sur, lola);
        enviar(adoptante, lola, List.of())
                .andExpect(status().isConflict());
    }

    @Test
    void regla2RechazaSolicitudDuplicadaActivaParaMismaMascota() throws Exception {
        ayuda.crearSolicitud(adoptante, lola);

        enviar(adoptante, lola, List.of())
                .andExpect(status().isConflict());
    }

    @Test
    void regla3RechazaCuartaSolicitudActivaDelMismoAdoptante() throws Exception {
        long m2 = ayuda.publicarMascota(sur, "Toby");
        long m3 = ayuda.publicarMascota(sur, "Milo");
        long m4 = ayuda.publicarMascota(sur, "Nina");

        ayuda.crearSolicitud(adoptante, lola);
        ayuda.crearSolicitud(adoptante, m2);
        ayuda.crearSolicitud(adoptante, m3);

        enviar(adoptante, m4, List.of())
                .andExpect(status().isConflict());
    }

    @Test
    void regla4RechazaAdoptanteSinPerfilOMenorDeEdad() throws Exception {
        String sinPerfil = ayuda.adoptanteSinPerfil("sinperfil@mail.com");
        enviar(sinPerfil, lola, List.of())
                .andExpect(status().isConflict());

        String menor = ayuda.adoptanteMenorDeEdad("menor@mail.com");
        enviar(menor, lola, List.of())
                .andExpect(status().isConflict());
    }

    @Test
    void regla5ValidaPreguntasObligatoriasOpcionalesTiposYPropiedad() throws Exception {
        long obligatoria = ayuda.crearPregunta(sur, "¿Tenés patio?", TipoPregunta.SI_NO, true, (short) 1);
        long opcional = ayuda.crearPregunta(sur, "Comentario", TipoPregunta.TEXTO, false, (short) 2);
        long numerica = ayuda.crearPregunta(sur, "Horas sola", TipoPregunta.NUMERO, false, (short) 3);
        long desactivada = ayuda.crearPregunta(sur, "Pregunta vieja", TipoPregunta.TEXTO, false, (short) 4);
        long deOtroRefugio = ayuda.crearPregunta(norte, "Pregunta del Norte", TipoPregunta.TEXTO, false, (short) 1);

        mvc.perform(delete("/api/v1/preguntas/{id}", desactivada)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur)))
                .andExpect(status().isNoContent());

        // Falta pregunta obligatoria -> 409
        enviar(adoptante, lola, List.of(new RespuestaDato(opcional, "Todo bien")))
                .andExpect(status().isConflict());

        // Tipo SI_NO inválido -> 409
        enviar(adoptante, lola, List.of(new RespuestaDato(obligatoria, "Tal vez")))
                .andExpect(status().isConflict());

        // Tipo NUMERO con letras -> 409
        enviar(adoptante, lola, List.of(
                new RespuestaDato(obligatoria, "SI"),
                new RespuestaDato(numerica, "cuatro")
        )).andExpect(status().isConflict());

        // Pregunta de otro refugio -> 409
        enviar(adoptante, lola, List.of(
                new RespuestaDato(obligatoria, "SI"),
                new RespuestaDato(deOtroRefugio, "Respuesta")
        )).andExpect(status().isConflict());

        // Pregunta desactivada -> 409
        enviar(adoptante, lola, List.of(
                new RespuestaDato(obligatoria, "SI"),
                new RespuestaDato(desactivada, "Respuesta")
        )).andExpect(status().isConflict());

        // Opcional sin responder + obligatoria válida -> 201
        enviar(adoptante, lola, List.of(new RespuestaDato(obligatoria, "no")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.respuestas", hasSize(1)))
                .andExpect(jsonPath("$.respuestas[0].valor").value("no"));
    }

    @Test
    void refugioNoPuedeCrearSolicitudYSinTokenResponde401() throws Exception {
        enviar(sur, lola, List.of())
                .andExpect(status().isForbidden());

        mvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonSolicitud(lola, List.of())))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions enviar(String token, long mascotaId, List<RespuestaDato> respuestas) throws Exception {
        return mvc.perform(post(URL)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonSolicitud(mascotaId, respuestas)));
    }
}
