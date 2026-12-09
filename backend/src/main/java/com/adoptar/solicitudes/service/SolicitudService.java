package com.adoptar.solicitudes.service;

import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.mascotas.dominio.MascotaDadaDeBajaEvent;
import com.adoptar.mascotas.service.MascotaService;
import com.adoptar.shared.exception.AccesoDenegadoException;
import com.adoptar.shared.exception.RecursoNoEncontradoException;
import com.adoptar.shared.exception.ReglaDeNegocioException;
import com.adoptar.solicitudes.dominio.Adopcion;
import com.adoptar.solicitudes.dominio.AdoptanteMenorDeEdadException;
import com.adoptar.solicitudes.dominio.Entrevista;
import com.adoptar.solicitudes.dominio.EstadoSolicitud;
import com.adoptar.solicitudes.dominio.LimiteSolicitudesActivasException;
import com.adoptar.solicitudes.dominio.ModalidadEntrevista;
import com.adoptar.solicitudes.dominio.Pregunta;
import com.adoptar.solicitudes.dominio.PreguntasObligatoriasIncompletasException;
import com.adoptar.solicitudes.dominio.RespuestaInvalidaException;
import com.adoptar.solicitudes.dominio.Solicitud;
import com.adoptar.solicitudes.dominio.SolicitudDuplicadaException;
import com.adoptar.solicitudes.dominio.SolicitudEstadoCambiadoEvent;
import com.adoptar.solicitudes.dominio.compatibilidad.EvaluacionCompatibilidad;
import com.adoptar.solicitudes.dominio.compatibilidad.EvaluadorCompatibilidad;
import com.adoptar.solicitudes.dto.AgendarEntrevistaRequest;
import com.adoptar.solicitudes.dto.CrearSolicitudRequest;
import com.adoptar.solicitudes.dto.RechazarSolicitudRequest;
import com.adoptar.solicitudes.dto.RegistrarEntregaRequest;
import com.adoptar.solicitudes.dto.RespuestaRequest;
import com.adoptar.solicitudes.dto.ResultadoEntrevistaRequest;
import com.adoptar.solicitudes.dto.SolicitudDetalleResponse;
import com.adoptar.solicitudes.dto.SolicitudResumenResponse;
import com.adoptar.solicitudes.repository.AdopcionRepository;
import com.adoptar.solicitudes.repository.EntrevistaRepository;
import com.adoptar.solicitudes.repository.PreguntaRepository;
import com.adoptar.solicitudes.repository.SolicitudRepository;
import com.adoptar.usuarios.dto.Pagina;
import com.adoptar.usuarios.dto.PerfilAdoptanteResponse;
import com.adoptar.usuarios.dto.UsuarioResponse;
import com.adoptar.usuarios.service.PerfilAdoptanteService;
import com.adoptar.usuarios.service.UsuarioService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * M3 · Solicitudes de adopción: casos de uso CU-13 a CU-20, los listados del panel del refugio (CU-23)
 * y la reacción a la baja de mascotas.
 */
@Service
public class SolicitudService {

    public static final int MAX_SOLICITUDES_ACTIVAS = 3;
    public static final String MOTIVO_OTRA_APROBADA = "Otra solicitud fue aprobada";
    static final int MAXIMO_POR_PAGINA = 100;
    /** Los avisos muestran la fecha de la entrevista en la hora de Argentina, no en UTC. */
    private static final ZoneId ZONA_ARGENTINA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final DateTimeFormatter FORMATO_ENTREVISTA = DateTimeFormatter.ofPattern("d/M/yyyy 'a las' HH:mm");

    private final SolicitudRepository solicitudes;
    private final PreguntaRepository preguntas;
    private final EntrevistaRepository entrevistas;
    private final AdopcionRepository adopciones;
    private final MascotaService mascotaService;
    private final PerfilAdoptanteService perfilAdoptanteService;
    private final UsuarioService usuarioService;
    private final EvaluadorCompatibilidad evaluadorCompatibilidad;
    private final ApplicationEventPublisher eventos;

    public SolicitudService(SolicitudRepository solicitudes,
                            PreguntaRepository preguntas,
                            EntrevistaRepository entrevistas,
                            AdopcionRepository adopciones,
                            MascotaService mascotaService,
                            PerfilAdoptanteService perfilAdoptanteService,
                            UsuarioService usuarioService,
                            EvaluadorCompatibilidad evaluadorCompatibilidad,
                            ApplicationEventPublisher eventos) {
        this.solicitudes = solicitudes;
        this.preguntas = preguntas;
        this.entrevistas = entrevistas;
        this.adopciones = adopciones;
        this.mascotaService = mascotaService;
        this.perfilAdoptanteService = perfilAdoptanteService;
        this.usuarioService = usuarioService;
        this.evaluadorCompatibilidad = evaluadorCompatibilidad;
        this.eventos = eventos;
    }

    /** CU-13 · Crea una solicitud validando perfil, edad, duplicados, cupo activo, disponibilidad y cuestionario. */
    @Transactional
    public SolicitudDetalleResponse crear(Long adoptanteId, CrearSolicitudRequest req) {
        perfilAdoptanteService.exigirPerfilCompleto(adoptanteId);
        PerfilAdoptanteResponse perfil = perfilAdoptanteService.obtener(adoptanteId);
        if (Period.between(perfil.fechaNacimiento(), LocalDate.now()).getYears() < 18) {
            throw new AdoptanteMenorDeEdadException();
        }

        Mascota mascota = mascotaService.obtener(req.mascotaId());
        if (solicitudes.existsByAdoptanteIdAndMascotaIdAndEstadoIn(
                adoptanteId, mascota.getId(), EstadoSolicitud.ACTIVAS)) {
            throw new SolicitudDuplicadaException();
        }
        if (solicitudes.countByAdoptanteIdAndEstadoIn(adoptanteId, EstadoSolicitud.ACTIVAS)
                >= MAX_SOLICITUDES_ACTIVAS) {
            throw new LimiteSolicitudesActivasException(MAX_SOLICITUDES_ACTIVAS);
        }

        Solicitud solicitud = Solicitud.crear(mascota, adoptanteId);
        registrarRespuestas(solicitud, mascota.getRefugioId(), req.respuestas());

        Solicitud guardada = solicitudes.save(solicitud);
        publicarCambio(guardada, adoptanteId, null);

        EvaluacionCompatibilidad compatibilidad = evaluadorCompatibilidad.evaluar(perfil, mascota);
        return SolicitudDetalleResponse.de(guardada, null, null, compatibilidad, adoptante(adoptanteId));
    }

    /** CU-14 · Lista las solicitudes enviadas por un adoptante, paginadas y más nuevas primero. */
    @Transactional(readOnly = true)
    public Pagina<SolicitudResumenResponse> listarMias(Long adoptanteId, EstadoSolicitud estado,
                                                       int pagina, int porPagina) {
        PageRequest pedido = paginadoPorDefecto(pagina, porPagina);
        Page<Solicitud> resultado = estado == null
                ? solicitudes.findByAdoptanteId(adoptanteId, pedido)
                : solicitudes.findByAdoptanteIdAndEstado(adoptanteId, estado, pedido);
        return Pagina.de(resultado, resumenConNombre());
    }

    /** CU-23 · Lista las solicitudes recibidas por un refugio, con filtro opcional por estado y mascota. */
    @Transactional(readOnly = true)
    public Pagina<SolicitudResumenResponse> listarRecibidas(Long refugioId, EstadoSolicitud estado, Long mascotaId,
                                                            int pagina, int porPagina) {
        PageRequest pedido = paginadoPorDefecto(pagina, porPagina);
        Page<Solicitud> resultado;
        if (mascotaId != null) {
            Mascota mascota = mascotaService.obtener(mascotaId);
            if (!mascota.perteneceA(refugioId)) {
                throw new AccesoDenegadoException("Esta mascota es de otro refugio");
            }
            resultado = estado == null
                    ? solicitudes.findByMascotaId(mascotaId, pedido)
                    : solicitudes.findByMascotaIdAndEstado(mascotaId, estado, pedido);
        } else {
            resultado = estado == null
                    ? solicitudes.findByMascotaRefugioId(refugioId, pedido)
                    : solicitudes.findByMascotaRefugioIdAndEstado(refugioId, estado, pedido);
        }
        return Pagina.de(resultado, resumenConNombre());
    }

    /** CU-14 y CU-23 · Obtiene el detalle completo de una solicitud si el usuario es dueño o ADMIN. */
    @Transactional(readOnly = true)
    public SolicitudDetalleResponse obtenerDetalle(Long solicitudId, Long usuarioId, String rol) {
        Solicitud solicitud = buscarPorId(solicitudId);
        if (!"ADMIN".equals(rol) && !solicitud.esDelAdoptante(usuarioId) && !solicitud.esDelRefugio(usuarioId)) {
            throw new AccesoDenegadoException("No tenés permiso para ver esta solicitud");
        }
        return armarDetalle(solicitud);
    }

    /** CU-16 · El refugio pasa la solicitud de ENVIADA a EN_REVISION. */
    @Transactional
    public SolicitudDetalleResponse tomarEnRevision(Long solicitudId, Long refugioId) {
        Solicitud solicitud = buscarDelRefugio(solicitudId, refugioId);
        solicitud.tomarEnRevision();
        publicarCambio(solicitud, refugioId, null);
        return armarDetalle(solicitud);
    }

    /** CU-17 · El refugio agenda una entrevista y pasa la solicitud a ENTREVISTA. */
    @Transactional
    public SolicitudDetalleResponse agendarEntrevista(Long solicitudId, Long refugioId, AgendarEntrevistaRequest req) {
        Solicitud solicitud = buscarDelRefugio(solicitudId, refugioId);
        if (entrevistas.findBySolicitudId(solicitudId).isPresent()) {
            throw new ReglaDeNegocioException("La solicitud ya tiene una entrevista agendada");
        }
        solicitud.pasarAEntrevista();
        Entrevista entrevista = entrevistas.save(
                Entrevista.agendar(solicitud, req.fecha(), req.modalidad(), req.notas()));
        publicarCambio(solicitud, refugioId, describirEntrevista(req.modalidad(), req.fecha()));
        return armarDetalle(solicitud, entrevista, adopciones.findBySolicitudId(solicitudId).orElse(null));
    }

    /** CU-17 · El refugio registra el resultado de la entrevista previamente agendada. */
    @Transactional
    public SolicitudDetalleResponse registrarResultadoEntrevista(Long solicitudId, Long refugioId,
                                                                 ResultadoEntrevistaRequest req) {
        Solicitud solicitud = buscarDelRefugio(solicitudId, refugioId);
        Entrevista entrevista = entrevistas.findBySolicitudId(solicitudId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Entrevista de solicitud", solicitudId));
        entrevista.registrarResultado(req.resultado(), req.notas());
        return armarDetalle(solicitud, entrevista, adopciones.findBySolicitudId(solicitudId).orElse(null));
    }

    /** CU-18 · Aprueba la solicitud, reserva la mascota y rechaza automáticamente las competidoras activas. */
    @Transactional
    public SolicitudDetalleResponse aprobar(Long solicitudId, Long refugioId) {
        Solicitud solicitud = buscarDelRefugio(solicitudId, refugioId);
        solicitud.aprobar();

        List<Solicitud> competidoras = solicitudes.findByMascotaIdAndEstadoIn(
                solicitud.getMascota().getId(), EstadoSolicitud.ACTIVAS);
        for (Solicitud otra : competidoras) {
            if (!otra.getId().equals(solicitud.getId())) {
                otra.rechazar(MOTIVO_OTRA_APROBADA);
                publicarCambio(otra, refugioId, MOTIVO_OTRA_APROBADA);
            }
        }

        publicarCambio(solicitud, refugioId, null);
        return armarDetalle(solicitud);
    }

    /** CU-19 · Rechaza la solicitud exigiendo un motivo. */
    @Transactional
    public SolicitudDetalleResponse rechazar(Long solicitudId, Long refugioId, RechazarSolicitudRequest req) {
        Solicitud solicitud = buscarDelRefugio(solicitudId, refugioId);
        solicitud.rechazar(req.motivo());
        publicarCambio(solicitud, refugioId, solicitud.getMotivoRechazo());
        return armarDetalle(solicitud);
    }

    /** CU-15 (y flujo alternativo de CU-20) · Cancela la solicitud (adoptante sobre cualquiera activa; refugio solo si está APROBADA). */
    @Transactional
    public SolicitudDetalleResponse cancelar(Long solicitudId, Long usuarioId, String rol) {
        Solicitud solicitud = buscarPorId(solicitudId);
        boolean autorizado = switch (rol) {
            case "ADOPTANTE" -> solicitud.esDelAdoptante(usuarioId);
            case "REFUGIO" -> solicitud.esDelRefugio(usuarioId)
                    && solicitud.getEstado() == EstadoSolicitud.APROBADA;
            default -> false;
        };
        if (!autorizado) {
            throw new AccesoDenegadoException("No tenés permiso para cancelar esta solicitud");
        }
        solicitud.cancelar();
        publicarCambio(solicitud, usuarioId, null);
        return armarDetalle(solicitud);
    }

    /** CU-20 · Registra la entrega de la mascota, completa la solicitud y marca la mascota como ADOPTADA. */
    @Transactional
    public SolicitudDetalleResponse registrarEntrega(Long solicitudId, Long refugioId, RegistrarEntregaRequest req) {
        Solicitud solicitud = buscarDelRefugio(solicitudId, refugioId);
        solicitud.completar();
        Adopcion adopcion = adopciones.save(
                Adopcion.registrar(solicitud, req.fechaEntrega(), req.observaciones()));
        publicarCambio(solicitud, refugioId, null);
        return armarDetalle(solicitud, entrevistas.findBySolicitudId(solicitudId).orElse(null), adopcion);
    }

    /** Regla 12 · Cuando un refugio da de baja una mascota, cancela todas sus solicitudes activas sin liberar. */
    @EventListener
    @Transactional
    public void alDarDeBajaMascota(MascotaDadaDeBajaEvent evento) {
        List<Solicitud> activas = solicitudes.findByMascotaIdAndEstadoIn(
                evento.mascotaId(), EstadoSolicitud.ACTIVAS);
        for (Solicitud solicitud : activas) {
            solicitud.cancelarPorBajaDeMascota();
            publicarCambio(solicitud, null, "La mascota fue dada de baja por el refugio");
        }
    }

    private void registrarRespuestas(Solicitud solicitud, Long refugioId, List<RespuestaRequest> respuestasEnviadas) {
        List<Pregunta> activas = preguntas.findByRefugioIdAndActivaTrueOrderByOrdenAscIdAsc(refugioId);
        Map<Long, Pregunta> preguntasPorId = activas.stream()
                .collect(Collectors.toMap(Pregunta::getId, Function.identity()));

        Map<Long, RespuestaRequest> respuestasPorPregunta = new LinkedHashMap<>();
        if (respuestasEnviadas != null) {
            for (RespuestaRequest respuesta : respuestasEnviadas) {
                if (!preguntasPorId.containsKey(respuesta.preguntaId())) {
                    throw new RespuestaInvalidaException(
                            "La pregunta " + respuesta.preguntaId() + " no pertenece al cuestionario activo del refugio");
                }
                if (respuestasPorPregunta.put(respuesta.preguntaId(), respuesta) != null) {
                    throw new RespuestaInvalidaException("No podés responder la misma pregunta más de una vez");
                }
            }
        }

        boolean faltanObligatorias = activas.stream()
                .filter(Pregunta::isObligatoria)
                .anyMatch(pregunta -> !respuestasPorPregunta.containsKey(pregunta.getId()));
        if (faltanObligatorias) {
            throw new PreguntasObligatoriasIncompletasException();
        }

        for (RespuestaRequest respuesta : respuestasPorPregunta.values()) {
            solicitud.agregarRespuesta(preguntasPorId.get(respuesta.preguntaId()), respuesta.valor());
        }
    }

    private Solicitud buscarPorId(Long solicitudId) {
        return solicitudes.findById(solicitudId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Solicitud", solicitudId));
    }

    private Solicitud buscarDelRefugio(Long solicitudId, Long refugioId) {
        Solicitud solicitud = buscarPorId(solicitudId);
        if (!solicitud.esDelRefugio(refugioId)) {
            throw new AccesoDenegadoException("Esta solicitud corresponde a otro refugio");
        }
        return solicitud;
    }

    private SolicitudDetalleResponse armarDetalle(Solicitud solicitud) {
        Entrevista entrevista = entrevistas.findBySolicitudId(solicitud.getId()).orElse(null);
        Adopcion adopcion = adopciones.findBySolicitudId(solicitud.getId()).orElse(null);
        return armarDetalle(solicitud, entrevista, adopcion);
    }

    /** "Entrevista por videollamada el 10/12/2026 a las 15:00" (va en el aviso que recibe el adoptante). */
    static String describirEntrevista(ModalidadEntrevista modalidad, Instant fecha) {
        return "Entrevista " + modalidad.descripcion() + " el " + FORMATO_ENTREVISTA.format(fecha.atZone(ZONA_ARGENTINA));
    }

    private SolicitudDetalleResponse armarDetalle(Solicitud solicitud, Entrevista entrevista, Adopcion adopcion) {
        EvaluacionCompatibilidad compatibilidad = null;
        if (perfilAdoptanteService.tienePerfilCompleto(solicitud.getAdoptanteId())) {
            PerfilAdoptanteResponse perfil = perfilAdoptanteService.obtener(solicitud.getAdoptanteId());
            compatibilidad = evaluadorCompatibilidad.evaluar(perfil, solicitud.getMascota());
        }
        return SolicitudDetalleResponse.de(solicitud, entrevista, adopcion, compatibilidad,
                adoptante(solicitud.getAdoptanteId()));
    }

    /** Nombre y contacto del adoptante, del módulo de usuarios: el refugio los necesita para coordinar. */
    private SolicitudDetalleResponse.AdoptanteResumen adoptante(Long adoptanteId) {
        UsuarioResponse usuario = usuarioService.obtener(adoptanteId);
        return new SolicitudDetalleResponse.AdoptanteResumen(usuario.id(), usuario.nombre(), usuario.email(),
                usuario.telefono());
    }

    /** Arma los resúmenes de una página buscando el nombre de cada adoptante una sola vez. */
    private Function<Solicitud, SolicitudResumenResponse> resumenConNombre() {
        Map<Long, String> nombres = new HashMap<>();
        return solicitud -> SolicitudResumenResponse.de(solicitud, nombres.computeIfAbsent(
                solicitud.getAdoptanteId(), id -> usuarioService.obtener(id).nombre()));
    }

    private void publicarCambio(Solicitud solicitud, Long hechoPor, String detalle) {
        eventos.publishEvent(new SolicitudEstadoCambiadoEvent(
                solicitud.getId(),
                solicitud.getAdoptanteId(),
                solicitud.getMascota().getRefugioId(),
                solicitud.getMascota().getNombre(),
                solicitud.getEstado(),
                hechoPor,
                detalle
        ));
    }

    private static PageRequest paginadoPorDefecto(int pagina, int porPagina) {
        return PageRequest.of(
                Math.max(pagina, 0),
                Math.clamp(porPagina, 1, MAXIMO_POR_PAGINA),
                Sort.by(Sort.Direction.DESC, "createdAt", "id")
        );
    }
}
