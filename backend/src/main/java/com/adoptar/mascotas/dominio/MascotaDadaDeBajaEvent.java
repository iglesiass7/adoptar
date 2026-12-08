package com.adoptar.mascotas.dominio;

/**
 * Evento de dominio: un refugio dio de baja una mascota (CU-10).
 * <p>
 * El módulo de solicitudes lo va a escuchar con {@code @EventListener} para cancelar las
 * solicitudes activas de esa mascota (regla 12), sin que mascotas tenga que conocer a
 * solicitudes (patrón Observer). Mientras M3 no exista, nadie lo escucha y no pasa nada.
 */
public record MascotaDadaDeBajaEvent(Long mascotaId) {
}
