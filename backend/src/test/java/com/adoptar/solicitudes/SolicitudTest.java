package com.adoptar.solicitudes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.adoptar.mascotas.dominio.DatosMascota;
import com.adoptar.mascotas.dominio.Especie;
import com.adoptar.mascotas.dominio.EstadoMascota;
import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.mascotas.dominio.Sexo;
import com.adoptar.mascotas.dominio.Tamanio;
import com.adoptar.solicitudes.dominio.Adopcion;
import com.adoptar.solicitudes.dominio.Entrevista;
import com.adoptar.solicitudes.dominio.EstadoSolicitud;
import com.adoptar.solicitudes.dominio.MascotaNoDisponibleException;
import com.adoptar.solicitudes.dominio.ModalidadEntrevista;
import com.adoptar.solicitudes.dominio.MotivoRechazoObligatorioException;
import com.adoptar.solicitudes.dominio.Pregunta;
import com.adoptar.solicitudes.dominio.RespuestaInvalidaException;
import com.adoptar.solicitudes.dominio.ResultadoEntrevista;
import com.adoptar.solicitudes.dominio.Solicitud;
import com.adoptar.solicitudes.dominio.TipoPregunta;
import com.adoptar.solicitudes.dominio.TransicionSolicitudInvalidaException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Reglas de dominio de {@link Solicitud}, {@link Pregunta}, {@link TipoPregunta},
 * {@link Entrevista} y {@link Adopcion}, sin Spring ni base de datos.
 */
class SolicitudTest {

    static final Long REFUGIO = 1L;
    static final Long ADOPTANTE = 10L;

    private static Mascota mascotaDisponible() {
        DatosMascota datos = new DatosMascota("Lola", Especie.PERRO, "Mestiza", Sexo.HEMBRA, Tamanio.MEDIANO,
                LocalDate.now().minusYears(2), true, true, true, null, "Buenos Aires", "Quilmes",
                List.of("https://example.com/lola.jpg"));
        return Mascota.publicar(REFUGIO, datos);
    }

    @Test
    void naceEnviadaYActivaSiMascotaEstaDisponible() {
        Mascota lola = mascotaDisponible();
        Solicitud solicitud = Solicitud.crear(lola, ADOPTANTE);

        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.ENVIADA);
        assertThat(solicitud.estaActiva()).isTrue();
        assertThat(solicitud.esDelAdoptante(ADOPTANTE)).isTrue();
        assertThat(solicitud.esDelAdoptante(99L)).isFalse();
        assertThat(solicitud.esDelRefugio(REFUGIO)).isTrue();
        assertThat(solicitud.esDelRefugio(99L)).isFalse();
    }

    @Test
    void noSePuedeCrearSolicitudSiMascotaNoEstaDisponible() {
        Mascota lola = mascotaDisponible();
        lola.reservar();

        assertThatThrownBy(() -> Solicitud.crear(lola, ADOPTANTE))
                .isInstanceOf(MascotaNoDisponibleException.class);
    }

    @Test
    void validaRespuestasSegunTipoPregunta() {
        Solicitud solicitud = Solicitud.crear(mascotaDisponible(), ADOPTANTE);
        Pregunta texto = Pregunta.crear(REFUGIO, "¿Por qué querés adoptar?", TipoPregunta.TEXTO, true, (short) 1);
        Pregunta siNo = Pregunta.crear(REFUGIO, "¿Tenés patio?", TipoPregunta.SI_NO, true, (short) 2);
        Pregunta numero = Pregunta.crear(REFUGIO, "¿Cuántas horas pasa solo?", TipoPregunta.NUMERO, false, (short) 3);

        solicitud.agregarRespuesta(texto, "  Amo los animales  ");
        solicitud.agregarRespuesta(siNo, "si");
        solicitud.agregarRespuesta(numero, " 4.5 ");

        assertThat(solicitud.getRespuestas()).hasSize(3);
        assertThat(solicitud.getRespuestas().get(0).getValor()).isEqualTo("Amo los animales");
        assertThat(solicitud.getRespuestas().get(1).getValor()).isEqualTo("si");
        assertThat(solicitud.getRespuestas().get(2).getValor()).isEqualTo("4.5");

        assertThatThrownBy(() -> solicitud.agregarRespuesta(texto, "   "))
                .isInstanceOf(RespuestaInvalidaException.class);
        assertThatThrownBy(() -> solicitud.agregarRespuesta(siNo, "Tal vez"))
                .isInstanceOf(RespuestaInvalidaException.class);
        assertThatThrownBy(() -> solicitud.agregarRespuesta(numero, "NaN"))
                .isInstanceOf(RespuestaInvalidaException.class);
        assertThatThrownBy(() -> solicitud.agregarRespuesta(numero, "abc"))
                .isInstanceOf(RespuestaInvalidaException.class);
    }

    @Test
    void recorreElCaminoCompletoConEntrevistaYCompletaAdopcion() {
        Mascota lola = mascotaDisponible();
        Solicitud solicitud = Solicitud.crear(lola, ADOPTANTE);

        solicitud.tomarEnRevision();
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.EN_REVISION);

        solicitud.pasarAEntrevista();
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.ENTREVISTA);

        solicitud.aprobar();
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.APROBADA);
        assertThat(solicitud.getFechaDecision()).isNotNull();
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.RESERVADA);

        solicitud.completar();
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.COMPLETADA);
        assertThat(solicitud.estaActiva()).isFalse();
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.ADOPTADA);
    }

    @Test
    void rechazarExigeTransicionValidaYMotivoNoVacio() {
        Solicitud solicitud = Solicitud.crear(mascotaDisponible(), ADOPTANTE);

        assertThatThrownBy(() -> solicitud.rechazar("   "))
                .isInstanceOf(MotivoRechazoObligatorioException.class);
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.ENVIADA);

        solicitud.rechazar("  No cumple requisitos de espacio  ");
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.RECHAZADA);
        assertThat(solicitud.getMotivoRechazo()).isEqualTo("No cumple requisitos de espacio");
        assertThat(solicitud.getFechaDecision()).isNotNull();
    }

    @Test
    void rechazarDesdeEstadoQueNoLoPermiteLanzaTransicionInvalida() {
        Mascota lola = mascotaDisponible();
        Solicitud solicitud = Solicitud.crear(lola, ADOPTANTE);
        solicitud.tomarEnRevision();
        solicitud.aprobar();

        assertThatThrownBy(() -> solicitud.rechazar(null))
                .isInstanceOf(TransicionSolicitudInvalidaException.class);
    }

    @Test
    void cancelarSolicitudAprobadaLiberaLaMascota() {
        Mascota lola = mascotaDisponible();
        Solicitud solicitud = Solicitud.crear(lola, ADOPTANTE);
        solicitud.tomarEnRevision();
        solicitud.aprobar();
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.RESERVADA);

        solicitud.cancelar();
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CANCELADA);
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.DISPONIBLE);
    }

    @Test
    void cancelarSolicitudEnviadaDejaLaMascotaDisponible() {
        Mascota lola = mascotaDisponible();
        Solicitud solicitud = Solicitud.crear(lola, ADOPTANTE);

        solicitud.cancelar();
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CANCELADA);
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.DISPONIBLE);
    }

    @Test
    void cancelarPorBajaDeMascotaNoLiberaLaMascota() {
        Mascota lola = mascotaDisponible();
        Solicitud solicitud = Solicitud.crear(lola, ADOPTANTE);
        solicitud.tomarEnRevision();
        solicitud.aprobar();
        lola.darDeBaja();

        solicitud.cancelarPorBajaDeMascota();
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CANCELADA);
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.NO_DISPONIBLE);
    }

    @Test
    void expirarSoloEsValidoDesdeEnviada() {
        Solicitud enviando = Solicitud.crear(mascotaDisponible(), ADOPTANTE);
        enviando.expirar();
        assertThat(enviando.getEstado()).isEqualTo(EstadoSolicitud.EXPIRADA);

        Solicitud enRevision = Solicitud.crear(mascotaDisponible(), ADOPTANTE);
        enRevision.tomarEnRevision();
        assertThatThrownBy(enRevision::expirar)
                .isInstanceOf(TransicionSolicitudInvalidaException.class);
    }

    @Test
    void noSePuedeAprobarDirectoDesdeEnviadaNiCompletarSinAprobar() {
        Solicitud solicitud = Solicitud.crear(mascotaDisponible(), ADOPTANTE);

        assertThatThrownBy(solicitud::aprobar).isInstanceOf(TransicionSolicitudInvalidaException.class);
        assertThatThrownBy(solicitud::completar).isInstanceOf(TransicionSolicitudInvalidaException.class);
    }

    @Test
    void preguntaEntrevistaYAdopcionFuncionanCorrectamente() {
        Pregunta pregunta = Pregunta.crear(REFUGIO, " ¿Tenés balcón? ", TipoPregunta.SI_NO, true, (short) 1);
        assertThat(pregunta.isActiva()).isTrue();
        assertThat(pregunta.perteneceA(REFUGIO)).isTrue();
        assertThat(pregunta.getTexto()).isEqualTo("¿Tenés balcón?");

        pregunta.actualizar("¿Tenés patio cerrado?", TipoPregunta.TEXTO, false, (short) 2);
        assertThat(pregunta.getTexto()).isEqualTo("¿Tenés patio cerrado?");
        assertThat(pregunta.getTipo()).isEqualTo(TipoPregunta.TEXTO);
        assertThat(pregunta.isObligatoria()).isFalse();
        assertThat(pregunta.getOrden()).isEqualTo((short) 2);

        pregunta.desactivar();
        assertThat(pregunta.isActiva()).isFalse();

        Solicitud solicitud = Solicitud.crear(mascotaDisponible(), ADOPTANTE);
        Instant fechaEntrevista = Instant.now().plusSeconds(86400);
        Entrevista entrevista = Entrevista.agendar(solicitud, fechaEntrevista,
                ModalidadEntrevista.VIDEOLLAMADA, "Link pendiente");
        assertThat(entrevista.getResultado()).isNull();
        entrevista.registrarResultado(ResultadoEntrevista.FAVORABLE, "Muy buen intercambio");
        assertThat(entrevista.getResultado()).isEqualTo(ResultadoEntrevista.FAVORABLE);
        assertThat(entrevista.getNotas()).isEqualTo("Muy buen intercambio");

        LocalDate hoy = LocalDate.now();
        Adopcion adopcion = Adopcion.registrar(solicitud, hoy, "Entregada con libreta sanitaria");
        assertThat(adopcion.getFechaEntrega()).isEqualTo(hoy);
        assertThat(adopcion.getObservaciones()).isEqualTo("Entregada con libreta sanitaria");
    }
}
