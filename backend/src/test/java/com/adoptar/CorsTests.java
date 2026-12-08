package com.adoptar;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * CORS (ver CorsConfig): el front configurado puede llamar a la API desde el navegador y otra
 * página no. En los tests vale el valor por defecto de CORS_ORIGENES: http://localhost:5173.
 * <p>
 * Antes de un pedido con token, el navegador manda una consulta previa (OPTIONS) preguntando
 * si puede. Eso es lo que se prueba acá.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class CorsTests {

    static final String FRONT = "http://localhost:5173";

    @Autowired
    MockMvc mvc;

    @Test
    void elFrontConfiguradoPuedeLlamarALaApiConSuToken() throws Exception {
        mvc.perform(options("/api/v1/solicitudes")
                        .header(HttpHeaders.ORIGIN, FRONT)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT));
    }

    @Test
    void elFrontTambienPuedeConsultarElEstadoDeLaApi() throws Exception {
        mvc.perform(options("/actuator/health")
                        .header(HttpHeaders.ORIGIN, FRONT)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT));
    }

    @Test
    void otraPaginaNoPuede() throws Exception {
        mvc.perform(options("/api/v1/mascotas")
                        .header(HttpHeaders.ORIGIN, "https://otro-sitio.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }
}
