package com.adoptar.solicitudes;

import static com.adoptar.solicitudes.SolicitudesDePrueba.bearer;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
 * CU-25 de punta a punta: cada paso del flujo real de solicitudes (M3) le genera el aviso a la
 * otra parte en notificaciones (M5), a través del evento SolicitudEstadoCambiadoEvent.
 * Solicitudes no conoce a notificaciones: si este test pasa, el patrón Observer está bien conectado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AvisosDelFlujoTests {

    static final String URL = "/api/v1/solicitudes";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    SolicitudesDePrueba ayuda;

    String sur;
    String ana;
    String bruno;
    long lola;

    @BeforeEach
    void preparar() throws Exception {
        SolicitudesDePrueba.vaciarBase(jdbc);
        ayuda = new SolicitudesDePrueba(mvc, jdbc);
        sur = ayuda.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");
        ana = ayuda.adoptanteConPerfil("ana@mail.com");
        bruno = ayuda.adoptanteConPerfil("bruno@mail.com");
        lola = ayuda.publicarMascota(sur, "Lola");
    }

    @Test
    void alEnviarUnaSolicitudLeAvisaAlRefugio() throws Exception {
        ayuda.crearSolicitud(ana, lola);

        avisos(sur)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_RECIBIDA"))
                .andExpect(jsonPath("$[0].mensaje").value("Recibiste una nueva solicitud de adopción para Lola"));
        avisos(ana).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void alAprobarUnaLeAvisaALaElegidaYLasDemasRecibenElRechazo() throws Exception {
        long deAna = ayuda.crearSolicitud(ana, lola);
        ayuda.crearSolicitud(bruno, lola);

        accion(sur, deAna, "revisar");
        accion(sur, deAna, "aprobar");

        // Las más nuevas primero
        avisos(ana)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_APROBADA"))
                .andExpect(jsonPath("$[0].mensaje").value("Tu solicitud para Lola fue aprobada"))
                .andExpect(jsonPath("$[1].tipo").value("SOLICITUD_EN_REVISION"));
        avisos(bruno)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_RECHAZADA"))
                .andExpect(jsonPath("$[0].mensaje").value("Tu solicitud para Lola fue rechazada: Otra solicitud fue aprobada"));
    }

    @Test
    void siElAdoptanteCancelaLeAvisaAlRefugio() throws Exception {
        long deAna = ayuda.crearSolicitud(ana, lola);

        accion(ana, deAna, "cancelar");

        avisos(sur)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_CANCELADA"))
                .andExpect(jsonPath("$[1].tipo").value("SOLICITUD_RECIBIDA"));
        avisos(ana).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void siElRefugioDaDeBajaLaMascotaLeAvisaAlAdoptante() throws Exception {
        ayuda.crearSolicitud(ana, lola);

        ayuda.darDeBajaMascota(sur, lola);

        avisos(ana)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_CANCELADA"))
                .andExpect(jsonPath("$[0].mensaje")
                        .value("Se canceló la solicitud de adopción para Lola: La mascota fue dada de baja por el refugio"));
    }

    @Test
    void laEntregaLeAvisaAlAdoptante() throws Exception {
        long deAna = ayuda.crearSolicitud(ana, lola);
        accion(sur, deAna, "revisar");
        accion(sur, deAna, "aprobar");

        mvc.perform(post(URL + "/{id}/entregar", deAna)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fechaEntrega": "%s", "observaciones": "Con su libreta sanitaria"}
                                """.formatted(LocalDate.now())))
                .andExpect(status().isOk());

        avisos(ana)
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].tipo").value("ADOPCION_COMPLETADA"))
                .andExpect(jsonPath("$[0].mensaje").value("Se concretó la adopción de Lola"));
    }

    @Test
    void alAgendarLaEntrevistaLeAvisaConLaFechaEnHoraArgentina() throws Exception {
        long deAna = ayuda.crearSolicitud(ana, lola);
        accion(sur, deAna, "revisar");

        mvc.perform(post(URL + "/{id}/entrevista", deAna)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fecha": "2030-03-15T18:30:00Z", "modalidad": "VIDEOLLAMADA"}
                                """))
                .andExpect(status().isOk());

        // 18:30 UTC son las 15:30 en Argentina (UTC-3): el aviso no muestra la hora UTC ni el enum crudo
        avisos(ana)
                .andExpect(jsonPath("$[0].tipo").value("ENTREVISTA_PROGRAMADA"))
                .andExpect(jsonPath("$[0].mensaje").value("Se programó una entrevista por tu solicitud para Lola: "
                        + "Entrevista por videollamada el 15/3/2030 a las 15:30"));
    }

    /** Un paso sin cuerpo del flujo: revisar, aprobar, cancelar. */
    private void accion(String token, long solicitudId, String accion) throws Exception {
        mvc.perform(post(URL + "/{id}/" + accion, solicitudId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk());
    }

    /** Las notificaciones del usuario, las más nuevas primero. */
    private ResultActions avisos(String token) throws Exception {
        return mvc.perform(get("/api/v1/notificaciones").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk());
    }
}
