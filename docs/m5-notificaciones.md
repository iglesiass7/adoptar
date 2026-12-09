# M5 · Notificaciones

Avisos automáticos a adoptantes y refugios cada vez que una solicitud cambia de estado, y la bandeja
de notificaciones de cada usuario. Los avisos quedan guardados en la base (el enunciado permite
"notificaciones simuladas en la base"); no se mandan mails. Código en
`backend/src/main/java/com/adoptar/notificaciones`. Tabla: `notificaciones`.

## Casos de uso

| CU | Nombre | Actor | Endpoint |
| --- | --- | --- | --- |
| CU-25 | Notificar cambio de estado de solicitud | Sistema | Sin endpoint: lo dispara el evento `SolicitudEstadoCambiadoEvent` |
| CU-26 | Ver mis notificaciones | Usuario | `GET /api/v1/notificaciones` (con `?soloNoLeidas=true` opcional), `GET /api/v1/notificaciones/no-leidas/cantidad`, `GET /api/v1/notificaciones/{id}`, `PATCH /api/v1/notificaciones/{id}/leida`, `PATCH /api/v1/notificaciones/marcar-todas-leidas`, `DELETE /api/v1/notificaciones/{id}` |
| CU-27 | Denunciar una publicación | Usuario | Opcional, no se hizo |
| CU-28 | Dashboard de métricas | Administrador | Opcional, no se hizo |

```mermaid
flowchart LR
    sistema(["⏱️ Sistema"])
    usuario(["👤 Usuario"])
    admin(["🛡️ Administrador"])

    subgraph M5 ["M5 · Notificaciones y administración"]
        cu25(["CU-25 Notificar cambio de estado"])
        cu26(["CU-26 Ver mis notificaciones"])
        cu27(["CU-27 Denunciar una publicación"])
        cu28(["CU-28 Dashboard de métricas"])
    end

    sistema --- cu25
    usuario --- cu26
    usuario --- cu27
    admin --- cu28

    classDef opcional stroke-dasharray: 6 4,color:#777777
    class cu27,cu28 opcional
```

En el front, la campanita del encabezado muestra cuántas hay sin leer (se actualiza al cambiar de
pantalla y cada minuto) y lleva a la bandeja, donde se marcan como leídas o se borran.

## Diagrama de clases

```mermaid
classDiagram
    direction LR

    class EntidadAuditada {
        <<abstract>>
        Instant createdAt
        Instant updatedAt
    }

    class Notificacion {
        Long id
        Long usuarioId
        TipoNotificacion tipo
        String mensaje
        boolean leida
        +crear(usuarioId, tipo, mensaje)$ Notificacion
        +marcarComoLeida()
    }

    class TipoNotificacion {
        <<enumeration>>
        SOLICITUD_RECIBIDA
        SOLICITUD_EN_REVISION
        ENTREVISTA_PROGRAMADA
        SOLICITUD_APROBADA
        SOLICITUD_RECHAZADA
        SOLICITUD_CANCELADA
        SOLICITUD_EXPIRADA
        ADOPCION_COMPLETADA
        SISTEMA
        +segun(estado)$ TipoNotificacion
        +mensaje(nombreMascota, detalle) String
    }

    class NotificacionService {
        +obtenerNotificacionesDeUsuario(usuarioId, soloNoLeidas)
        +contarNoLeidas(usuarioId) long
        +marcarComoLeida(id, usuarioId)
        +marcarTodasComoLeidas(usuarioId)
        +eliminar(id, usuarioId)
        +alCambiarEstadoSolicitud(evento)
    }

    class SolicitudEstadoCambiadoEvent {
        <<record · M3>>
        Long solicitudId
        Long adoptanteId
        Long refugioId
        String nombreMascota
        EstadoSolicitud estadoNuevo
        Long hechoPor
        String detalle
    }

    EntidadAuditada <|-- Notificacion
    Notificacion --> TipoNotificacion
    NotificacionService ..> Notificacion
    NotificacionService ..> SolicitudEstadoCambiadoEvent : escucha
```

Capas del módulo:

| Capa | Clases |
| --- | --- |
| Controller | `NotificacionController` |
| Service | `NotificacionService` |
| Repository | `NotificacionRepository` |
| Dominio | `Notificacion`, `TipoNotificacion` |

## Qué aviso genera cada cambio

| La solicitud pasa a | Tipo | Texto | Le llega a |
| --- | --- | --- | --- |
| `ENVIADA` | `SOLICITUD_RECIBIDA` | "Recibiste una nueva solicitud de adopción para Lola" | Refugio |
| `EN_REVISION` | `SOLICITUD_EN_REVISION` | "El refugio empezó a revisar tu solicitud para Lola" | Adoptante |
| `ENTREVISTA` | `ENTREVISTA_PROGRAMADA` | "Se programó una entrevista por tu solicitud para Lola: Entrevista por videollamada el 15/3/2030 a las 15:30" | Adoptante |
| `APROBADA` | `SOLICITUD_APROBADA` | "Tu solicitud para Lola fue aprobada" | Adoptante |
| `RECHAZADA` | `SOLICITUD_RECHAZADA` | "Tu solicitud para Lola fue rechazada: (motivo)" | Adoptante |
| `CANCELADA` | `SOLICITUD_CANCELADA` | "Se canceló la solicitud de adopción para Lola" | La otra parte |
| `EXPIRADA` | `SOLICITUD_EXPIRADA` | "La solicitud para Lola venció porque pasaron 30 días sin revisión" | Adoptante |
| `COMPLETADA` | `ADOPCION_COMPLETADA` | "Se concretó la adopción de Lola" | Adoptante |

**A quién le llega:** el evento dice quién hizo el cambio (`hechoPor`). Si fue el adoptante (enviar o
cancelar), le llega al refugio; en cualquier otro caso (el refugio o el sistema), al adoptante. Por
eso una cancelación le llega al refugio si canceló el adoptante, y al adoptante si la canceló el
refugio o la baja de la mascota.

El texto se arma con la plantilla del tipo y el detalle del evento, si lo hay (el motivo del rechazo,
la fecha de la entrevista). Si pasa de 500 caracteres, se recorta para que entre en la columna.

## Reglas de negocio y dónde se controlan

| Regla | Dónde |
| --- | --- |
| Regla 15: todo cambio de estado de una solicitud genera un aviso | `NotificacionService.alCambiarEstadoSolicitud`, que escucha `SolicitudEstadoCambiadoEvent` |
| El aviso se crea solo si el cambio se confirmó | `@TransactionalEventListener(phase = AFTER_COMMIT)` |
| Si el aviso falla, el cambio de estado no se pierde | El aviso se guarda en una transacción aparte (`REQUIRES_NEW`) |
| Cada usuario ve, marca y borra solo las suyas | Las consultas filtran por `usuarioId` (`findByIdAndUsuarioId`); una ajena responde 404 |
| El usuario sale del token, nunca de un parámetro | `NotificacionController` usa `@AuthenticationPrincipal Jwt` |
| Un aviso siempre tiene destinatario, tipo y un texto de hasta 500 caracteres | Constructor de `Notificacion` |

Los tests: `NotificacionesTests` (de punta a punta: bandeja, contador, permisos y avisos por evento,
incluido que no se avise nada si la transacción se deshace), `NotificacionTest` (unitario: textos,
recorte y validaciones) y `AvisosDelFlujoTests` en M3 (cada paso real del flujo genera su aviso).

## Decisiones de diseño

- **Observer con eventos de Spring.** M3 publica el evento y no sabe que M5 existe; M5 lo escucha.
  La dependencia va en un solo sentido (M5 conoce a M3). Agregar avisos por mail sería un listener
  más, sin tocar M3. Explicado en
  [decisiones de diseño](decisiones-de-diseno.md#22-observer-eventos-de-dominio).
- **Después del commit y en otra transacción.** Así nunca se avisa una aprobación que después se
  deshizo, y un problema al guardar el aviso no deshace la aprobación. `fallbackExecution = true`
  hace que el aviso se cree igual si el evento se publica fuera de una transacción.
- **El tipo sale del estado** con `TipoNotificacion.segun(estado)`: un `switch` sobre el enum que el
  compilador obliga a completar si se agrega un estado nuevo.
- **El mensaje se guarda armado**, no se arma al mostrarlo: la notificación cuenta lo que pasó en su
  momento aunque después cambie el nombre de la mascota.
- **Borrado físico.** A diferencia del resto del sistema, una notificación borrada se elimina: es del
  usuario y no la referencia nadie.

## Cómo interactúa con los otros módulos

- **M3 · Solicitudes:** escucha `SolicitudEstadoCambiadoEvent`, que publican `SolicitudService` y
  `ExpiracionSolicitudesService`. Usa `EstadoSolicitud` para elegir el tipo de aviso.
- Ningún módulo depende de M5.

## Límites conocidos

- No se mandan mails ni notificaciones push: los avisos se ven en la app.
- La bandeja no está paginada: trae todas las notificaciones del usuario.
- Los eventos viven en memoria: si la aplicación se cae justo entre el commit y la creación del
  aviso, ese aviso se pierde (la solución sería el patrón Transactional Outbox).
- CU-27 (denunciar) y CU-28 (métricas) son opcionales y no se hicieron.
