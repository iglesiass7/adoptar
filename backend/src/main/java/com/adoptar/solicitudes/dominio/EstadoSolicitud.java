package com.adoptar.solicitudes.dominio;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ciclo de vida de una solicitud de adopción (patrón State): cada estado sabe a cuáles se puede
 * pasar.
 * <pre>
 * ENVIADA     → EN_REVISION, RECHAZADA, EXPIRADA, CANCELADA
 * EN_REVISION → ENTREVISTA, APROBADA, RECHAZADA, CANCELADA
 * ENTREVISTA  → APROBADA, RECHAZADA, CANCELADA
 * APROBADA    → COMPLETADA, CANCELADA
 * </pre>
 * COMPLETADA, RECHAZADA, CANCELADA y EXPIRADA son finales: de ahí no se sale.
 * Debe coincidir con el CHECK {@code ck_solicitudes_estado} de V1.
 */
public enum EstadoSolicitud {

    ENVIADA {
        @Override
        public Set<EstadoSolicitud> siguientes() {
            return EnumSet.of(EN_REVISION, RECHAZADA, EXPIRADA, CANCELADA);
        }
    },
    EN_REVISION {
        @Override
        public Set<EstadoSolicitud> siguientes() {
            return EnumSet.of(ENTREVISTA, APROBADA, RECHAZADA, CANCELADA);
        }
    },
    ENTREVISTA {
        @Override
        public Set<EstadoSolicitud> siguientes() {
            return EnumSet.of(APROBADA, RECHAZADA, CANCELADA);
        }
    },
    APROBADA {
        @Override
        public Set<EstadoSolicitud> siguientes() {
            return EnumSet.of(COMPLETADA, CANCELADA);
        }
    },
    /** Estado final: la entrega se concretó y la mascota fue adoptada. */
    COMPLETADA,
    /** Estado final: el refugio rechazó la solicitud con un motivo. */
    RECHAZADA,
    /** Estado final: el adoptante canceló o la mascota fue dada de baja. */
    CANCELADA,
    /** Estado final: expiró sin respuesta del refugio dentro del plazo. */
    EXPIRADA;

    /** Estados no finales que cuentan como solicitud en curso (reglas 2, 3 y 7). */
    public static final Set<EstadoSolicitud> ACTIVAS = EnumSet.of(ENVIADA, EN_REVISION, ENTREVISTA, APROBADA);

    /** Estados a los que se puede pasar desde este. Por defecto ninguno: es un estado final. */
    public Set<EstadoSolicitud> siguientes() {
        return EnumSet.noneOf(EstadoSolicitud.class);
    }

    public boolean puedePasarA(EstadoSolicitud destino) {
        return destino != null && siguientes().contains(destino);
    }

    public boolean esActiva() {
        return ACTIVAS.contains(this);
    }

    public boolean esFinal() {
        return siguientes().isEmpty();
    }
}
