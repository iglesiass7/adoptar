/**
 * M5 — Notificaciones.
 * <p>
 * Avisos a los usuarios ante cada cambio de estado de una solicitud (patrón Observer,
 * con eventos de dominio). Casos de uso CU-25 (avisos automáticos) y CU-26 (ver mis
 * notificaciones). Tabla: {@code notificaciones}.
 * <p>
 * Cómo se generan: el módulo de solicitudes publica su
 * {@code com.adoptar.solicitudes.dominio.SolicitudEstadoCambiadoEvent} y {@code NotificacionService}
 * lo escucha. El estado nuevo define el tipo de aviso, y el aviso le llega a la otra parte
 * (si el cambio lo hizo el adoptante, al refugio; si no, al adoptante). Se crea recién cuando
 * la transacción de la solicitud se confirma, y en una transacción aparte.
 * <p>
 * La dependencia va en un solo sentido: notificaciones conoce a solicitudes, y solicitudes no
 * sabe que existen las notificaciones.
 * <p>
 * Dentro del paquete se respetan las capas: Controller → Service → Repository → Dominio.
 * <ul>
 *   <li>Controller: endpoints para listar, contar, ver, marcar como leídas y borrar.</li>
 *   <li>Service: lógica de negocio de las notificaciones y el listener del evento.</li>
 *   <li>Repository: acceso a la base de datos.</li>
 *   <li>Dominio: la entidad y los tipos de aviso (cada uno arma su texto).</li>
 * </ul>
 */
package com.adoptar.notificaciones;
