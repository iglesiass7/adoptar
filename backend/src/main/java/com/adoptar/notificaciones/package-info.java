/**
 * M5 — Notificaciones.
 * <p>
 * Avisos a los usuarios ante cada cambio de estado de una solicitud (patrón Observer,
 * con eventos de dominio). Casos de uso CU-25 y CU-26. Tabla: {@code notificaciones}.
 * <p>
 * Cómo se generan: el módulo que cambia el estado de una solicitud publica un
 * {@code SolicitudEstadoCambiadoEvent} y {@code NotificacionService} lo escucha. El aviso se
 * crea recién cuando esa transacción se confirma, y en una transacción aparte.
 * <p>
 * Dentro del paquete se respetan las capas: Controller → Service → Repository → Dominio.
 * <ul>
 *   <li>Controller: endpoints para listar, contar, ver, marcar como leídas y borrar.</li>
 *   <li>Service: lógica de negocio de las notificaciones y el listener del evento.</li>
 *   <li>Repository: acceso a la base de datos.</li>
 *   <li>Dominio: la entidad, los tipos de aviso (cada uno arma su texto) y el evento.</li>
 * </ul>
 */
package com.adoptar.notificaciones;
