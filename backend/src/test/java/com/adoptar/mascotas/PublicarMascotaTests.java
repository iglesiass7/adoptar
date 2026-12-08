package com.adoptar.mascotas;

import static com.adoptar.mascotas.RefugiosDePrueba.bearer;
import static com.adoptar.mascotas.RefugiosDePrueba.mascota;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.adoptar.TestcontainersConfiguration;
import java.time.LocalDate;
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
 * CU-06 · Publicar una mascota: solo un refugio verificado, con al menos una foto y los tres
 * datos de salud.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class PublicarMascotaTests {

    static final String LOLA = mascota("Lola", "PERRO", "MEDIANO", LocalDate.of(2023, 3, 1));

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    RefugiosDePrueba cuentas;

    @BeforeEach
    void preparar() {
        RefugiosDePrueba.vaciarBase(jdbc);
        cuentas = new RefugiosDePrueba(mvc, jdbc);
    }

    @Test
    void unRefugioVerificadoPublicaYLaMascotaNaceDisponible() throws Exception {
        String sur = cuentas.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");

        publicar(sur, LOLA)
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith("/api/v1/mascotas/")))
                .andExpect(jsonPath("$.nombre").value("Lola"))
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"))
                .andExpect(jsonPath("$.fotos", hasSize(1)))
                .andExpect(jsonPath("$.refugio.razonSocial").value("Refugio Sur"));
    }

    @Test
    void siNoMandaUbicacionUsaLaDelRefugio() throws Exception {
        String sur = cuentas.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");

        publicar(sur, LOLA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.provincia").value("Buenos Aires"))
                .andExpect(jsonPath("$.localidad").value("Quilmes"));
    }

    @Test
    void respetaLaUbicacionPropiaSiEstaEnUnHogarDeTransito() throws Exception {
        String sur = cuentas.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");

        publicar(sur, mascota("Mora", "GATO", "CHICO", null, "Buenos Aires", "Bernal"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.localidad").value("Bernal"));
    }

    @Test
    void ignoraElEstadoYElRefugioQueMandaElCliente() throws Exception {
        String sur = cuentas.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");

        publicar(sur, LOLA.replace("\"nombre\"", "\"estado\": \"ADOPTADA\", \"refugioId\": 999, \"nombre\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"))
                .andExpect(jsonPath("$.refugio.id").value(1));
    }

    @Test
    void unRefugioPendienteNoPuedePublicar() throws Exception {
        String nuevo = cuentas.refugioPendiente("nuevo@refugio.org", "30-22222222-2", "Refugio Nuevo");

        publicar(nuevo, LOLA)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("verificado")));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM mascotas", Integer.class)).isZero();
    }

    @Test
    void sinFotosRespondeCon400() throws Exception {
        String sur = cuentas.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");

        publicar(sur, LOLA.replace("[\"https://example.com/lola.jpg\"]", "[]"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unaFotoQueNoEsUnaUrlRespondeCon400() throws Exception {
        String sur = cuentas.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");

        publicar(sur, LOLA.replace("https://example.com/lola.jpg", "lola.jpg"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sinUnDatoDeSaludRespondeCon400() throws Exception {
        String sur = cuentas.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");

        publicar(sur, LOLA.replace("\"vacunado\": true, ", ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unAdoptanteNoPuedePublicar() throws Exception {
        String ana = cuentas.adoptante("ana@mail.com");

        publicar(ana, LOLA).andExpect(status().isForbidden());
    }

    @Test
    void sinTokenRespondeCon401() throws Exception {
        mvc.perform(post("/api/v1/mascotas").contentType(MediaType.APPLICATION_JSON).content(LOLA))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions publicar(String token, String json) throws Exception {
        return mvc.perform(post("/api/v1/mascotas")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}
