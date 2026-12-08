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
import com.adoptar.solicitudes.dominio.EstadoSolicitud;
import com.adoptar.solicitudes.dominio.SolicitudEstadoCambiadoEvent;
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
 * CU-25 y CU-26 · Los avisos automáticos y ver mis notificaciones.
 * <p>
 * Las notificaciones se generan como en la app real: publicando el evento del módulo de
 * solicitudes dentro de una transacción (patrón Observer). El flujo completo con solicitudes
 * de verdad está en {@code com.adoptar.solicitudes.AvisosDelFlujoTests}.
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

    /** Carla es una adoptante; Sur, el refugio de la mascota. Token e id de cada una. */
    String carla;
    long carlaId;
    String sur;
    long surId;

    @BeforeEach
    void preparar() throws Exception {
        jdbc.execute("TRUNCATE usuarios RESTART IDENTITY CASCADE");
        carla = adoptante("carla@mail.com");
        carlaId = idDe("carla@mail.com");
        sur = refugio("sur@refugio.org", "30-71234567-1");
        surId = idDe("sur@refugio.org");
    }

    @Test
    void siElRefugioCambiaLaSolicitudLeAvisaAlAdoptante() throws Exception {
        avisarAlAdoptante(carlaId, EstadoSolicitud.RECHAZADA, "el patio no tiene cerco");

        listar(carla, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_RECHAZADA"))
                .andExpect(jsonPath("$[0].mensaje").value("Tu solicitud para Lola fue rechazada: el patio no tiene cerco"))
                .andExpect(jsonPath("$[0].leida").value(false))
                .andExpect(jsonPath("$[0].fechaCreacion").isNotEmpty());
        listar(sur, false).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void siElAdoptanteEnviaUnaSolicitudLeAvisaAlRefugio() throws Exception {
        avisarAlRefugio(EstadoSolicitud.ENVIADA);

        listar(sur, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_RECIBIDA"))
                .andExpect(jsonPath("$[0].mensaje").value("Recibiste una nueva solicitud de adopción para Lola"));
        listar(carla, false).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unaCancelacionLeLlegaALaOtraParte() throws Exception {
        avisarAlRefugio(EstadoSolicitud.CANCELADA);                        // la canceló Carla
        avisarAlAdoptante(carlaId, EstadoSolicitud.CANCELADA, null);       // la canceló el refugio

        listar(sur, false)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_CANCELADA"));
        listar(carla, false)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_CANCELADA"));
    }

    @Test
    void losCambiosQueHaceElSistemaLeLleganAlAdoptante() throws Exception {
        // Vencimiento a los 30 días: no lo hizo nadie (hechoPor = null)
        publicar(evento(carlaId, EstadoSolicitud.EXPIRADA, null, null), carlaId);

        listar(carla, false)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("SOLICITUD_EXPIRADA"));
    }

    @Test
    void siLaTransaccionQuePublicoElEventoSeDeshaceNoSeAvisaNada() throws Exception {
        new TransactionTemplate(transacciones).executeWithoutResult(transaccion -> {
            eventos.publishEvent(evento(carlaId, EstadoSolicitud.APROBADA, surId, null));
            transaccion.setRollbackOnly();
        });

        listar(carla, false).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void lasMasNuevasPrimeroYSePuedenFiltrarLasNoLeidas() throws Exception {
        long vieja = avisarAlAdoptante(carlaId, EstadoSolicitud.EN_REVISION, null);
        avisarAlAdoptante(carlaId, EstadoSolicitud.ENTREVISTA, "el jueves a las 18");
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
        long primera = avisarAlAdoptante(carlaId, EstadoSolicitud.EN_REVISION, null);
        avisarAlAdoptante(carlaId, EstadoSolicitud.ENTREVISTA, null);
        contarNoLeidas(carla).andExpect(status().isOk()).andExpect(content().string("2"));

        marcarLeida(carla, primera)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(primera))
                .andExpect(jsonPath("$.leida").value(true));

        contarNoLeidas(carla).andExpect(content().string("1"));
    }

    @Test
    void marcarTodasComoLeidasDejaElContadorEnCero() throws Exception {
        avisarAlAdoptante(carlaId, EstadoSolicitud.EN_REVISION, null);
        avisarAlAdoptante(carlaId, EstadoSolicitud.ENTREVISTA, null);

        mvc.perform(patch(URL + "/marcar-todas-leidas").header(HttpHeaders.AUTHORIZATION, bearer(carla)))
                .andExpect(status().isNoContent());

        contarNoLeidas(carla).andExpect(content().string("0"));
        listar(carla, true).andExpect(jsonPath("$", hasSize(0)));
        listar(carla, false).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void borrarUnaNotificacion() throws Exception {
        long id = avisarAlAdoptante(carlaId, EstadoSolicitud.CANCELADA, null);

        borrar(carla, id).andExpect(status().isNoContent());

        ver(carla, id).andExpect(status().isNotFound());
        listar(carla, false).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void lasDeOtroUsuarioNoSePuedenVerNiTocar() throws Exception {
        String juan = adoptante("juan@mail.com");
        long deJuan = avisarAlAdoptante(idDe("juan@mail.com"), EstadoSolicitud.APROBADA, null);
        avisarAlAdoptante(carlaId, EstadoSolicitud.RECHAZADA, "no tiene patio");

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
        avisarAlAdoptante(juanId, EstadoSolicitud.APROBADA, null);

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

    /** El refugio cambió la solicitud del adoptante: el aviso le llega al adoptante. Devuelve su id. */
    private long avisarAlAdoptante(long adoptanteId, EstadoSolicitud estado, String detalle) {
        return publicar(evento(adoptanteId, estado, surId, detalle), adoptanteId);
    }

    /** Carla hizo el cambio (enviar, cancelar): el aviso le llega al refugio. Devuelve su id. */
    private long avisarAlRefugio(EstadoSolicitud estado) {
        return publicar(evento(carlaId, estado, carlaId, null), surId);
    }

    /**
     * Publica el evento dentro de una transacción que se confirma, como lo hace el módulo de
     * solicitudes. Devuelve el id de la última notificación del destinatario.
     */
    private long publicar(SolicitudEstadoCambiadoEvent evento, long destinatario) {
        new TransactionTemplate(transacciones).executeWithoutResult(transaccion -> eventos.publishEvent(evento));
        return jdbc.queryForObject("SELECT max(id) FROM notificaciones WHERE usuario_id = ?", Long.class, destinatario);
    }

    /** Un cambio en una solicitud por Lola, la mascota del refugio Sur. */
    private SolicitudEstadoCambiadoEvent evento(long adoptanteId, EstadoSolicitud estado, Long hechoPor, String detalle) {
        return new SolicitudEstadoCambiadoEvent(1L, adoptanteId, surId, "Lola", estado, hechoPor, detalle);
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

    /** Registra un refugio por la API e inicia sesión. Devuelve el token. */
    private String refugio(String email, String cuit) throws Exception {
        mvc.perform(post("/api/v1/auth/registro/refugio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s", "nombre": "Refugio Sur",
                                 "razonSocial": "Refugio Sur", "cuit": "%s",
                                 "provincia": "Buenos Aires", "localidad": "Quilmes"}
                                """.formatted(email, CLAVE, cuit)))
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
