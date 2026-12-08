package com.adoptar.mascotas;

import static com.adoptar.mascotas.RefugiosDePrueba.bearer;
import static com.adoptar.mascotas.RefugiosDePrueba.mascota;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.adoptar.TestcontainersConfiguration;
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
 * CU-09 y CU-10 · Editar y dar de baja una mascota: solo el refugio que la publicó.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class EditarYDarDeBajaMascotaTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    RefugiosDePrueba cuentas;

    /** Token del refugio que publicó a Lola. */
    String sur;

    long lola;

    @BeforeEach
    void preparar() throws Exception {
        RefugiosDePrueba.vaciarBase(jdbc);
        cuentas = new RefugiosDePrueba(mvc, jdbc);
        sur = cuentas.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");
        lola = cuentas.publicar(sur, mascota("Lola", "PERRO", "MEDIANO", null));
    }

    @Test
    void elRefugioQueLaPublicoLaEdita() throws Exception {
        editar(sur, mascota("Lola Mora", "PERRO", "GRANDE", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Lola Mora"))
                .andExpect(jsonPath("$.tamanio").value("GRANDE"))
                .andExpect(jsonPath("$.fotos[0]").value("https://example.com/lola-mora.jpg"))
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"));

        mvc.perform(get("/api/v1/mascotas/{id}", lola))
                .andExpect(jsonPath("$.nombre").value("Lola Mora"));
    }

    @Test
    void otroRefugioNoPuedeEditarla() throws Exception {
        String norte = cuentas.refugioVerificado("norte@refugio.org", "30-33333333-3", "Refugio Norte");

        editar(norte, mascota("Otra", "GATO", "CHICO", null))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Esta mascota es de otro refugio"));
    }

    @Test
    void darDeBajaLaDejaNoDisponibleYSaleDelCatalogo() throws Exception {
        cuentas.darDeBaja(sur, lola);

        mvc.perform(get("/api/v1/mascotas/{id}", lola))
                .andExpect(jsonPath("$.estado").value("NO_DISPONIBLE"));
        mvc.perform(get("/api/v1/mascotas"))
                .andExpect(jsonPath("$.totalElementos").value(0));
    }

    @Test
    void darDeBajaDosVecesNoFalla() throws Exception {
        cuentas.darDeBaja(sur, lola);
        cuentas.darDeBaja(sur, lola);
    }

    @Test
    void otroRefugioNoPuedeDarlaDeBaja() throws Exception {
        String norte = cuentas.refugioVerificado("norte@refugio.org", "30-33333333-3", "Refugio Norte");

        darDeBaja(norte).andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/mascotas/{id}", lola))
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"));
    }

    @Test
    void unaMascotaAdoptadaNoSePuedeDarDeBaja() throws Exception {
        jdbc.update("UPDATE mascotas SET estado = 'ADOPTADA' WHERE id = ?", lola);

        darDeBaja(sur).andExpect(status().isConflict());
    }

    private ResultActions editar(String token, String json) throws Exception {
        return mvc.perform(put("/api/v1/mascotas/{id}", lola)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions darDeBaja(String token) throws Exception {
        return mvc.perform(delete("/api/v1/mascotas/{id}", lola)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }
}
