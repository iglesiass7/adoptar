package com.adoptar.solicitudes;

import static com.adoptar.solicitudes.SolicitudesDePrueba.bearer;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.adoptar.TestcontainersConfiguration;
import com.adoptar.solicitudes.service.ExpiracionSolicitudesService;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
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

/**
 * CU-14 a CU-21 · Ciclo de vida completo de solicitudes: listados, detalle, revisión, entrevista,
 * aprobación atómica con rechazo de competidoras, rechazo con motivo, cancelación, entrega,
 * expiración a 30 días, baja de mascota y permisos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class FlujoSolicitudTests {

    static final String URL = "/api/v1/solicitudes";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ExpiracionSolicitudesService expiracionSolicitudesService;

    SolicitudesDePrueba ayuda;

    String sur;
    String norte;
    String ana;
    String bruno;
    String carla;
    long lola;

    @BeforeEach
    void preparar() throws Exception {
        SolicitudesDePrueba.vaciarBase(jdbc);
        ayuda = new SolicitudesDePrueba(mvc, jdbc);
        sur = ayuda.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");
        norte = ayuda.refugioVerificado("norte@refugio.org", "30-33333333-3", "Refugio Norte");
        ana = ayuda.adoptanteConPerfil("ana@mail.com");
        bruno = ayuda.adoptanteConPerfil("bruno@mail.com");
        carla = ayuda.adoptanteConPerfil("carla@mail.com");
        lola = ayuda.publicarMascota(sur, "Lola");
    }

    @Test
    void aprobarUnaSolicitudReservaLaMascotaYRechazaCompetidoras() throws Exception {
        long sRevision = ayuda.crearSolicitud(ana, lola);
        long sEntrevista = ayuda.crearSolicitud(bruno, lola);
        long sEnviada = ayuda.crearSolicitud(carla, lola);

        revisar(sur, sRevision);
        revisar(sur, sEntrevista);
        agendarEntrevista(sur, sEntrevista);

        // El refugio aprueba la que está en ENTREVISTA
        mvc.perform(post(URL + "/{id}/aprobar", sEntrevista)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"))
                .andExpect(jsonPath("$.fechaDecision").isNotEmpty());

        // La mascota pasa a RESERVADA
        mvc.perform(get("/api/v1/mascotas/{id}", lola))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RESERVADA"));

        // Las otras dos (EN_REVISION y ENVIADA) pasan automáticamente a RECHAZADA con el motivo esperado
        mvc.perform(get(URL + "/{id}", sRevision).header(HttpHeaders.AUTHORIZATION, bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADA"))
                .andExpect(jsonPath("$.motivoRechazo").value("Otra solicitud fue aprobada"))
                .andExpect(jsonPath("$.fechaDecision").isNotEmpty());

        mvc.perform(get(URL + "/{id}", sEnviada).header(HttpHeaders.AUTHORIZATION, bearer(carla)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADA"))
                .andExpect(jsonPath("$.motivoRechazo").value("Otra solicitud fue aprobada"))
                .andExpect(jsonPath("$.fechaDecision").isNotEmpty());
    }

    @Test
    void cancelarSolicitudAprobadaLiberaMascotaYRefugioNoCancelaEnviada() throws Exception {
        long s1 = ayuda.crearSolicitud(ana, lola);
        long s2 = ayuda.crearSolicitud(bruno, lola);

        // Un refugio NO puede cancelar una solicitud en ENVIADA -> 403
        mvc.perform(post(URL + "/{id}/cancelar", s2)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur)))
                .andExpect(status().isForbidden());

        // El adoptante sí cancela s2 en ENVIADA
        mvc.perform(post(URL + "/{id}/cancelar", s2)
                        .header(HttpHeaders.AUTHORIZATION, bearer(bruno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        // s1 se aprueba -> mascota RESERVADA -> adoptante la cancela -> mascota DISPONIBLE
        revisar(sur, s1);
        aprobar(sur, s1);
        mvc.perform(post(URL + "/{id}/cancelar", s1)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
        mvc.perform(get("/api/v1/mascotas/{id}", lola))
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"));

        // Nueva solicitud aprobada -> refugio cancela por caída de adopción -> mascota DISPONIBLE
        long s3 = ayuda.crearSolicitud(carla, lola);
        revisar(sur, s3);
        aprobar(sur, s3);
        mvc.perform(post(URL + "/{id}/cancelar", s3)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
        mvc.perform(get("/api/v1/mascotas/{id}", lola))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"));
    }

    @Test
    void darDeBajaMascotaCancelaSolicitudesActivasSinError() throws Exception {
        long sAprobada = ayuda.crearSolicitud(ana, lola);
        revisar(sur, sAprobada);
        aprobar(sur, sAprobada);

        long toby = ayuda.publicarMascota(sur, "Toby");
        long sEnviada = ayuda.crearSolicitud(bruno, toby);

        ayuda.darDeBajaMascota(sur, lola);
        ayuda.darDeBajaMascota(sur, toby);

        mvc.perform(get("/api/v1/mascotas/{id}", lola))
                .andExpect(jsonPath("$.estado").value("NO_DISPONIBLE"));
        mvc.perform(get(URL + "/{id}", sAprobada).header(HttpHeaders.AUTHORIZATION, bearer(ana)))
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        mvc.perform(get("/api/v1/mascotas/{id}", toby))
                .andExpect(jsonPath("$.estado").value("NO_DISPONIBLE"));
        mvc.perform(get(URL + "/{id}", sEnviada).header(HttpHeaders.AUTHORIZATION, bearer(bruno)))
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
    }

    @Test
    void circuitoCompletoConEntrevistaYEntregaMarcaMascotaAdoptada() throws Exception {
        long solicitudId = ayuda.crearSolicitud(ana, lola);

        revisar(sur, solicitudId);
        agendarEntrevista(sur, solicitudId);

        mvc.perform(put(URL + "/{id}/entrevista", solicitudId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"resultado": "FAVORABLE", "notas": "Excelente predisposición"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entrevista.resultado").value("FAVORABLE"))
                .andExpect(jsonPath("$.entrevista.notas").value("Excelente predisposición"));

        aprobar(sur, solicitudId);

        LocalDate fechaEntrega = LocalDate.now();
        mvc.perform(post(URL + "/{id}/entregar", solicitudId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fechaEntrega": "%s", "observaciones": "Entregada con libreta sanitaria"}
                                """.formatted(fechaEntrega)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADA"))
                .andExpect(jsonPath("$.adopcion.fechaEntrega").value(fechaEntrega.toString()))
                .andExpect(jsonPath("$.adopcion.observaciones").value("Entregada con libreta sanitaria"));

        mvc.perform(get("/api/v1/mascotas/{id}", lola))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ADOPTADA"));
    }

    @Test
    void rechazarSinMotivoResponde400YConMotivoDejaEstadoRechazada() throws Exception {
        long solicitudId = ayuda.crearSolicitud(ana, lola);

        mvc.perform(post(URL + "/{id}/rechazar", solicitudId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"   \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post(URL + "/{id}/rechazar", solicitudId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"No tiene cerco perimetral\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADA"))
                .andExpect(jsonPath("$.motivoRechazo").value("No tiene cerco perimetral"))
                .andExpect(jsonPath("$.fechaDecision").isNotEmpty());
    }

    @Test
    void expiraSolicitudesEnviadasDeMasDe30DiasYNoTocaEnRevision() throws Exception {
        long sEnviadaVencida = ayuda.crearSolicitud(ana, lola);
        long sEnRevisionVieja = ayuda.crearSolicitud(bruno, lola);
        revisar(sur, sEnRevisionVieja);

        Timestamp hace31Dias = Timestamp.from(Instant.now().minus(31, ChronoUnit.DAYS));
        jdbc.update("UPDATE solicitudes SET created_at = ? WHERE id IN (?, ?)",
                hace31Dias, sEnviadaVencida, sEnRevisionVieja);

        expiracionSolicitudesService.expirarVencidas();

        mvc.perform(get(URL + "/{id}", sEnviadaVencida).header(HttpHeaders.AUTHORIZATION, bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EXPIRADA"));

        mvc.perform(get(URL + "/{id}", sEnRevisionVieja).header(HttpHeaders.AUTHORIZATION, bearer(bruno)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_REVISION"));
    }

    @Test
    void listadosYPermisosDeAcceso() throws Exception {
        long toby = ayuda.publicarMascota(sur, "Toby");
        long s1 = ayuda.crearSolicitud(ana, lola);
        long s2 = ayuda.crearSolicitud(ana, toby);
        revisar(sur, s2);

        // Adoptante lista mias con y sin filtro de estado
        mvc.perform(get(URL + "/mias").header(HttpHeaders.AUTHORIZATION, bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(2)))
                .andExpect(jsonPath("$.totalElementos").value(2));

        mvc.perform(get(URL + "/mias")
                        .param("estado", "EN_REVISION")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andExpect(jsonPath("$.contenido[0].id").value(s2));

        // Refugio lista recibidas filtrando por mascotaId y estado
        mvc.perform(get(URL + "/recibidas")
                        .param("mascotaId", String.valueOf(lola))
                        .param("estado", "ENVIADA")
                        .header(HttpHeaders.AUTHORIZATION, bearer(sur)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andExpect(jsonPath("$.contenido[0].id").value(s1));

        // Otro refugio no puede filtrar recibidas por mascota ajena ni operar sobre s1/s2
        mvc.perform(get(URL + "/recibidas")
                        .param("mascotaId", String.valueOf(lola))
                        .header(HttpHeaders.AUTHORIZATION, bearer(norte)))
                .andExpect(status().isForbidden());

        mvc.perform(get(URL + "/{id}", s1).header(HttpHeaders.AUTHORIZATION, bearer(norte)))
                .andExpect(status().isForbidden());
        mvc.perform(post(URL + "/{id}/revisar", s1).header(HttpHeaders.AUTHORIZATION, bearer(norte)))
                .andExpect(status().isForbidden());
        mvc.perform(post(URL + "/{id}/aprobar", s2).header(HttpHeaders.AUTHORIZATION, bearer(norte)))
                .andExpect(status().isForbidden());
        mvc.perform(post(URL + "/{id}/rechazar", s1)
                        .header(HttpHeaders.AUTHORIZATION, bearer(norte))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"No corresponde\"}"))
                .andExpect(status().isForbidden());

        // Otro adoptante no puede ver detalle ni cancelar
        mvc.perform(get(URL + "/{id}", s1).header(HttpHeaders.AUTHORIZATION, bearer(bruno)))
                .andExpect(status().isForbidden());
        mvc.perform(post(URL + "/{id}/cancelar", s1).header(HttpHeaders.AUTHORIZATION, bearer(bruno)))
                .andExpect(status().isForbidden());

        // Admin sí puede ver el detalle
        String admin = ayuda.admin("admin@adoptar.org");
        mvc.perform(get(URL + "/{id}", s1).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(s1));

        // Sin token -> 401
        mvc.perform(get(URL + "/mias")).andExpect(status().isUnauthorized());
        mvc.perform(get(URL + "/recibidas")).andExpect(status().isUnauthorized());
        mvc.perform(get(URL + "/{id}", s1)).andExpect(status().isUnauthorized());
    }

    private void revisar(String tokenRefugio, long solicitudId) throws Exception {
        mvc.perform(post(URL + "/{id}/revisar", solicitudId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenRefugio)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_REVISION"));
    }

    private void agendarEntrevista(String tokenRefugio, long solicitudId) throws Exception {
        Instant fecha = Instant.now().plus(2, ChronoUnit.DAYS);
        mvc.perform(post(URL + "/{id}/entrevista", solicitudId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenRefugio))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fecha": "%s", "modalidad": "VIDEOLLAMADA", "notas": "Enviar link"}
                                """.formatted(fecha)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENTREVISTA"))
                .andExpect(jsonPath("$.entrevista.modalidad").value("VIDEOLLAMADA"));
    }

    private void aprobar(String tokenRefugio, long solicitudId) throws Exception {
        mvc.perform(post(URL + "/{id}/aprobar", solicitudId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenRefugio)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"));
    }
}
