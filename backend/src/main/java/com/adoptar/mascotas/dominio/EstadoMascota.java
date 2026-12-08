package com.adoptar.mascotas.dominio;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ciclo de vida de una mascota (patrón State): cada estado sabe a cuáles se puede pasar.
 * <pre>
 * DISPONIBLE → RESERVADA      se aprueba una solicitud     (regla 7)
 * RESERVADA  → ADOPTADA       se registra la entrega       (regla 8)
 * RESERVADA  → DISPONIBLE     se cayó la adopción          (regla 9)
 * DISPONIBLE → NO_DISPONIBLE  el refugio la da de baja     (regla 12)
 * RESERVADA  → NO_DISPONIBLE  el refugio la da de baja     (regla 12)
 * </pre>
 * ADOPTADA y NO_DISPONIBLE son finales: de ahí no se sale.
 * Tiene que decir lo mismo que el diagrama de docs/README.md y que el CHECK ck_mascotas_estado de V1.
 */
public enum EstadoMascota {

    DISPONIBLE {
        @Override
        public Set<EstadoMascota> siguientes() {
            return EnumSet.of(RESERVADA, NO_DISPONIBLE);
        }
    },
    RESERVADA {
        @Override
        public Set<EstadoMascota> siguientes() {
            return EnumSet.of(ADOPTADA, DISPONIBLE, NO_DISPONIBLE);
        }
    },
    /** Estado final: la mascota ya tiene familia. */
    ADOPTADA,
    /** Estado final: el refugio la dio de baja. */
    NO_DISPONIBLE;

    /** Estados a los que se puede pasar desde este. Por defecto ninguno: es un estado final. */
    public Set<EstadoMascota> siguientes() {
        return EnumSet.noneOf(EstadoMascota.class);
    }

    public boolean puedePasarA(EstadoMascota destino) {
        return siguientes().contains(destino);
    }
}
