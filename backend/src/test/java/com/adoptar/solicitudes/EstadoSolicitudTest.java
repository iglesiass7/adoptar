package com.adoptar.solicitudes;

import static org.assertj.core.api.Assertions.assertThat;

import com.adoptar.solicitudes.dominio.EstadoSolicitud;
import org.junit.jupiter.api.Test;

/**
 * Reglas de la máquina de estados {@link EstadoSolicitud}, sin Spring ni base de datos.
 */
class EstadoSolicitudTest {

    @Test
    void estadosActivosYFinalesSonComplementarios() {
        for (EstadoSolicitud estado : EstadoSolicitud.values()) {
            assertThat(estado.esActiva()).isNotEqualTo(estado.esFinal());
        }
        assertThat(EstadoSolicitud.ACTIVAS).containsExactlyInAnyOrder(
                EstadoSolicitud.ENVIADA,
                EstadoSolicitud.EN_REVISION,
                EstadoSolicitud.ENTREVISTA,
                EstadoSolicitud.APROBADA
        );
    }

    @Test
    void transicionesPermitidasDesdeEnviada() {
        assertThat(EstadoSolicitud.ENVIADA.siguientes()).containsExactlyInAnyOrder(
                EstadoSolicitud.EN_REVISION,
                EstadoSolicitud.RECHAZADA,
                EstadoSolicitud.EXPIRADA,
                EstadoSolicitud.CANCELADA
        );
        assertThat(EstadoSolicitud.ENVIADA.puedePasarA(EstadoSolicitud.APROBADA)).isFalse();
        assertThat(EstadoSolicitud.ENVIADA.puedePasarA(EstadoSolicitud.ENTREVISTA)).isFalse();
        assertThat(EstadoSolicitud.ENVIADA.puedePasarA(EstadoSolicitud.COMPLETADA)).isFalse();
    }

    @Test
    void transicionesPermitidasDesdeEnRevision() {
        assertThat(EstadoSolicitud.EN_REVISION.siguientes()).containsExactlyInAnyOrder(
                EstadoSolicitud.ENTREVISTA,
                EstadoSolicitud.APROBADA,
                EstadoSolicitud.RECHAZADA,
                EstadoSolicitud.CANCELADA
        );
        assertThat(EstadoSolicitud.EN_REVISION.puedePasarA(EstadoSolicitud.EXPIRADA)).isFalse();
        assertThat(EstadoSolicitud.EN_REVISION.puedePasarA(EstadoSolicitud.COMPLETADA)).isFalse();
    }

    @Test
    void transicionesPermitidasDesdeEntrevista() {
        assertThat(EstadoSolicitud.ENTREVISTA.siguientes()).containsExactlyInAnyOrder(
                EstadoSolicitud.APROBADA,
                EstadoSolicitud.RECHAZADA,
                EstadoSolicitud.CANCELADA
        );
        assertThat(EstadoSolicitud.ENTREVISTA.puedePasarA(EstadoSolicitud.EN_REVISION)).isFalse();
        assertThat(EstadoSolicitud.ENTREVISTA.puedePasarA(EstadoSolicitud.COMPLETADA)).isFalse();
    }

    @Test
    void transicionesPermitidasDesdeAprobada() {
        assertThat(EstadoSolicitud.APROBADA.siguientes()).containsExactlyInAnyOrder(
                EstadoSolicitud.COMPLETADA,
                EstadoSolicitud.CANCELADA
        );
        assertThat(EstadoSolicitud.APROBADA.puedePasarA(EstadoSolicitud.RECHAZADA)).isFalse();
        assertThat(EstadoSolicitud.APROBADA.puedePasarA(EstadoSolicitud.EXPIRADA)).isFalse();
    }

    @Test
    void estadosFinalesNoTienenTransicionesSalientes() {
        for (EstadoSolicitud finalEstado : new EstadoSolicitud[]{
                EstadoSolicitud.COMPLETADA,
                EstadoSolicitud.RECHAZADA,
                EstadoSolicitud.CANCELADA,
                EstadoSolicitud.EXPIRADA
        }) {
            assertThat(finalEstado.esFinal()).isTrue();
            assertThat(finalEstado.siguientes()).isEmpty();
            for (EstadoSolicitud destino : EstadoSolicitud.values()) {
                assertThat(finalEstado.puedePasarA(destino)).isFalse();
            }
        }
    }

    @Test
    void destinoNuloNuncaEsValido() {
        assertThat(EstadoSolicitud.ENVIADA.puedePasarA(null)).isFalse();
    }
}
