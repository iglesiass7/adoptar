package com.adoptar.notificaciones;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.adoptar.notificaciones.dominio.Notificacion;
import com.adoptar.notificaciones.dominio.TipoNotificacion;
import com.adoptar.solicitudes.dominio.EstadoSolicitud;
import org.junit.jupiter.api.Test;

/**
 * Reglas de la notificación y armado de los textos, sin Spring ni base de datos:
 * corren al instante y no necesitan Docker.
 */
class NotificacionTest {

    static final Long USUARIO = 1L;

    @Test
    void naceSinLeerYSePuedeMarcarComoLeida() {
        Notificacion aviso = Notificacion.crear(USUARIO, TipoNotificacion.SISTEMA, "Bienvenida a AdoptAR");

        assertThat(aviso.isLeida()).isFalse();
        aviso.marcarComoLeida();
        assertThat(aviso.isLeida()).isTrue();
    }

    @Test
    void guardaElMensajeSinEspaciosDeMas() {
        Notificacion aviso = Notificacion.crear(USUARIO, TipoNotificacion.SISTEMA, "  Bienvenida  ");

        assertThat(aviso.getMensaje()).isEqualTo("Bienvenida");
    }

    @Test
    void noAceptaUnMensajeVacioNiMasLargoQueLaColumna() {
        assertThatThrownBy(() -> Notificacion.crear(USUARIO, TipoNotificacion.SISTEMA, "   "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Notificacion.crear(USUARIO, TipoNotificacion.SISTEMA, "x".repeat(501)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void necesitaUsuarioYTipo() {
        assertThatThrownBy(() -> Notificacion.crear(null, TipoNotificacion.SISTEMA, "Hola"))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Notificacion.crear(USUARIO, null, "Hola"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void cadaEstadoDeLaSolicitudTieneSuAviso() {
        assertThat(TipoNotificacion.segun(EstadoSolicitud.ENVIADA)).isEqualTo(TipoNotificacion.SOLICITUD_RECIBIDA);
        assertThat(TipoNotificacion.segun(EstadoSolicitud.EN_REVISION)).isEqualTo(TipoNotificacion.SOLICITUD_EN_REVISION);
        assertThat(TipoNotificacion.segun(EstadoSolicitud.ENTREVISTA)).isEqualTo(TipoNotificacion.ENTREVISTA_PROGRAMADA);
        assertThat(TipoNotificacion.segun(EstadoSolicitud.APROBADA)).isEqualTo(TipoNotificacion.SOLICITUD_APROBADA);
        assertThat(TipoNotificacion.segun(EstadoSolicitud.RECHAZADA)).isEqualTo(TipoNotificacion.SOLICITUD_RECHAZADA);
        assertThat(TipoNotificacion.segun(EstadoSolicitud.CANCELADA)).isEqualTo(TipoNotificacion.SOLICITUD_CANCELADA);
        assertThat(TipoNotificacion.segun(EstadoSolicitud.EXPIRADA)).isEqualTo(TipoNotificacion.SOLICITUD_EXPIRADA);
        assertThat(TipoNotificacion.segun(EstadoSolicitud.COMPLETADA)).isEqualTo(TipoNotificacion.ADOPCION_COMPLETADA);
    }

    @Test
    void cadaTipoArmaSuPropioTexto() {
        // Al refugio le avisa que recibió una solicitud; al adoptante, cómo va la suya
        assertThat(TipoNotificacion.SOLICITUD_RECIBIDA.mensaje("Lola", null))
                .isEqualTo("Recibiste una nueva solicitud de adopción para Lola");
        assertThat(TipoNotificacion.SOLICITUD_APROBADA.mensaje("Lola", null))
                .isEqualTo("Tu solicitud para Lola fue aprobada");
    }

    @Test
    void elDetalleVaAlFinal() {
        assertThat(TipoNotificacion.SOLICITUD_RECHAZADA.mensaje("Lola", "  el patio no tiene cerco "))
                .isEqualTo("Tu solicitud para Lola fue rechazada: el patio no tiene cerco");
    }

    @Test
    void sinNombreDeMascotaDiceLaMascota() {
        assertThat(TipoNotificacion.ADOPCION_COMPLETADA.mensaje(null, null))
                .isEqualTo("Se concretó la adopción de la mascota");
    }

    @Test
    void losAvisosDelSistemaSonSoloElDetalle() {
        assertThat(TipoNotificacion.SISTEMA.mensaje(null, "Tu refugio fue verificado"))
                .isEqualTo("Tu refugio fue verificado");
    }

    @Test
    void unTextoMuyLargoSeRecortaParaQueEntreEnLaColumna() {
        String texto = TipoNotificacion.SOLICITUD_RECHAZADA.mensaje("Lola", "x".repeat(1000));

        assertThat(texto).hasSize(Notificacion.LARGO_MAXIMO).endsWith("…");
        assertThat(Notificacion.crear(USUARIO, TipoNotificacion.SOLICITUD_RECHAZADA, texto).getMensaje())
                .isEqualTo(texto);
    }
}
