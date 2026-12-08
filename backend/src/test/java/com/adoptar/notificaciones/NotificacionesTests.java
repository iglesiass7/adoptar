package com.adoptar.notificaciones;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.adoptar.TestcontainersConfiguration;
import com.adoptar.notificaciones.dominio.SolicitudEstadoCambiadoEvent;
import com.adoptar.notificaciones.dominio.TipoNotificacion;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * CU-25 y CU-26 · Ver mis notificaciones y marcarlas como leídas.
 * <p>
 * Las notificaciones se generan como en la app real: publicando el evento de cambio de estado
 * de una solicitud dentro de una transacción (patrón Observer).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class NotificacionesTests {

    static final String URL = "/api/v1/notificaciones";
    static final String CLAVE = "clave-segura";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ApplicationEventPublisher eventos;

    @Autowired
    PlatformTransactionManager transacciones;

    /** Token y id de Carla, una adoptante. */
    String carla;
    long carlaId;

    @BeforeEach
    void preparar() throws Exception {
        jdbc.execute("TRUNCATE usuarios RESTART IDENTITY CASCADE");
        carla = adoptante("carla@mail.com");
        carlaId = idDe("carla@mail.com");
    }

    @Test
    void elCambioDeEstadoDeUnaSolicitudLeLlegaAlAdoptante() throws Exception {
        notificar(carlaId, TipoNotificacion.SOLICITUD_RECHAZADA, "el patio no tiene cerco");

        listar(carla, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_RECHAZADA"))
                .andExpect(jsonPath("$[0].mensaje").value("Tu solicitud para Lola fue rechazada: el patio no tiene cerco"))
                .andExpect(jsonPath("$[0].leida").value(false))
                .andExpect(jsonPath("$[0].fechaCreacion").isNotEmpty());
    }

    @Test
    void siLaTransaccionQuePublicoElEventoSeDeshaceNoSeAvisaNada() throws Exception {
        new TransactionTemplate(transacciones).executeWithoutResult(transaccion -> {
            eventos.publishEvent(evento(carlaId, TipoNotificacion.SOLICITUD_APROBADA, null));
            transaccion.setRollbackOnly();
        });

        listar(carla, false).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unRefugioTambienVeSusNotificaciones() throws Exception {
        mvc.perform(post("/api/v1/auth/registro/refugio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "sur@refugio.org", "password": "%s", "nombre": "Refugio Sur",
                                 "razonSocial": "Refugio Sur", "cuit": "30-71234567-1",
                                 "provincia": "Buenos Aires", "localidad": "Quilmes"}
                                """.formatted(CLAVE)))
                .andExpect(status().isCreated());
        String sur = token("sur@refugio.org");

        notificar(idDe("sur@refugio.org"), TipoNotificacion.SOLICITUD_RECIBIDA, null);

        listar(sur, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].mensaje").value("Recibiste una nueva solicitud de adopción para Lola"));
    }

    @Test
    void lasMasNuevasPrimeroYSePuedenFiltrarLasNoLeidas() throws Exception {
        long vieja = notificar(carlaId, TipoNotificacion.SOLICITUD_EN_REVISION, null);
        notificar(carlaId, TipoNotificacion.ENTREVISTA_PROGRAMADA, "el jueves a las 18");
        marcarLeida(carla, vieja).andExpect(status().isOk());

        listar(carla, false)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].tipo").value("ENTREVISTA_PROGRAMADA"))
                .andExpect(jsonPath("$[1].tipo").value("SOLICITUD_EN_REVISION"));
        listar(carla, true)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("ENTREVISTA_PROGRAMADA"));
    }

    @Test
    void marcarUnaComoLeidaBajaElContador() throws Exception {
        long primera = notificar(carlaId, TipoNotificacion.SOLICITUD_EN_REVISION, null);
        notificar(carlaId, TipoNotificacion.ENTREVISTA_PROGRAMADA, null);
        contarNoLeidas(carla).andExpect(status().isOk()).andExpect(content().string("2"));

        marcarLeida(carla, primera)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(primera))
                .andExpect(jsonPath("$.leida").value(true));

        contarNoLeidas(carla).andExpect(content().string("1"));
    }

    @Test
    void marcarTodasComoLeidasDejaElContadorEnCero() throws Exception {
        notificar(carlaId, TipoNotificacion.SOLICITUD_EN_REVISION, null);
        notificar(carlaId, TipoNotificacion.ENTREVISTA_PROGRAMADA, null);

        mvc.perform(patch(URL + "/marcar-todas-leidas").header(HttpHeaders.AUTHORIZATION, bearer(carla)))
                .andExpect(status().isNoContent());

        contarNoLeidas(carla).andExpect(content().string("0"));
        listar(carla, true).andExpect(jsonPath("$", hasSize(0)));
        listar(carla, false).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void borrarUnaNotificacion() throws Exception {
        long id = notificar(carlaId, TipoNotificacion.SOLICITUD_CANCELADA, null);

        borrar(carla, id).andExpect(status().isNoContent());

        ver(carla, id).andExpect(status().isNotFound());
        listar(carla, false).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void lasDeOtroUsuarioNoSePuedenVerNiTocar() throws Exception {
        String juan = adoptante("juan@mail.com");
        long deJuan = notificar(idDe("juan@mail.com"), TipoNotificacion.SOLICITUD_APROBADA, null);
        notificar(carlaId, TipoNotificacion.SOLICITUD_RECHAZADA, null);

        listar(carla, false)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_RECHAZADA"));

        // Para Carla, la de Juan "no existe": 404 y no 403, así no se puede averiguar qué ids hay
        ver(carla, deJuan).andExpect(status().isNotFound());
        marcarLeida(carla, deJuan).andExpect(status().isNotFound());
        borrar(carla, deJuan).andExpect(status().isNotFound());

        // y a Juan no se le tocó nada
        ver(juan, deJuan)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leida").value(false));
    }

    @Test
    void elUsuarioSaleDelTokenYNoDeUnEncabezado() throws Exception {
        adoptante("juan@mail.com");
        long juanId = idDe("juan@mail.com");
        notificar(juanId, TipoNotificacion.SOLICITUD_APROBADA, null);

        // La primera versión aceptaba X-Usuario-Id: no tiene que servir para ver las de otro
        mvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, bearer(carla)).header("X-Usuario-Id", juanId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get(URL).header("X-Usuario-Id", juanId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL + "/no-leidas/cantidad")).andExpect(status().isUnauthorized());
    }

    // ----- Ayudas -----

    /**
     * Publica el evento dentro de una transacción que se confirma, como lo va a hacer el módulo
     * de solicitudes. Devuelve el id de la notificación que se creó.
     */
    private long notificar(long usuarioId, TipoNotificacion tipo, String detalle) {
        new TransactionTemplate(transacciones)
                .executeWithoutResult(transaccion -> eventos.publishEvent(evento(usuarioId, tipo, detalle)));
        return jdbc.queryForObject("SELECT max(id) FROM notificaciones WHERE usuario_id = ?", Long.class, usuarioId);
    }

    private static SolicitudEstadoCambiadoEvent evento(long usuarioId, TipoNotificacion tipo, String detalle) {
        return new SolicitudEstadoCambiadoEvent(usuarioId, 1L, tipo, "Lola", tipo.name(), detalle);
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

    private ResultActions listar(String token, boolean soloNoLeidas) throws Exception {
        return mvc.perform(get(URL)
                .param("soloNoLeidas", String.valueOf(soloNoLeidas))
                .header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    private ResultActions contarNoLeidas(String token) throws Exception {
        return mvc.perform(get(URL + "/no-leidas/cantidad").header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    private ResultActions ver(String token, long id) throws Exception {
        return mvc.perform(get(URL + "/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    private ResultActions marcarLeida(String token, long id) throws Exception {
        return mvc.perform(patch(URL + "/{id}/leida", id).header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    private ResultActions borrar(String token, long id) throws Exception {
        return mvc.perform(delete(URL + "/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
