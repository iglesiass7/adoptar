# Casos de uso

La numeración es la del enunciado del proyecto: **28 casos de uso**, de los cuales 22 son el MVP
obligatorio y 6 son opcionales. Están hechos los 22 del MVP. De los opcionales no se hizo ninguno, y
además hay algunos **extras** que no estaban en el enunciado pero la app necesitaba (por ejemplo,
cambiar la contraseña).

## Actores

| Actor | Quién es | Cómo lo reconoce el sistema |
| --- | --- | --- |
| Visitante | Cualquiera, sin cuenta | Pedido sin token |
| Adoptante | Persona registrada que quiere adoptar | Token con rol `ADOPTANTE` |
| Refugio | Organización que publica mascotas. Solo publica si está verificada | Token con rol `REFUGIO` |
| Administrador | El equipo de AdoptAR | Token con rol `ADMIN` |
| Sistema | Lo que pasa solo: la tarea programada y los avisos por eventos | Sin usuario |

Adoptante, Refugio y Administrador son **usuarios**: comparten los casos de uso de cualquier usuario
(iniciar sesión, ver notificaciones, gestionar la cuenta) y también pueden hacer todo lo que hace un
visitante.

## Diagramas

Un diagrama por actor, así se leen sin cruces. Los casos con borde punteado son los opcionales que no
se hicieron; los celestes son los extras.

### Visitante y cualquier usuario

```mermaid
flowchart LR
    visitante(["👤 Visitante"])
    usuario(["👤 Usuario"])
    adoptante(["👤 Adoptante"])
    refugio(["🏠 Refugio"])
    admin(["🛡️ Administrador"])

    adoptante -.->|es un| usuario
    refugio -.->|es un| usuario
    admin -.->|es un| usuario

    subgraph publico ["Sin cuenta"]
        cu01(["CU-01 Registrarse como adoptante"])
        cu02(["CU-02 Registrarse como refugio"])
        cu07(["CU-07 Buscar y filtrar mascotas"])
        cu08(["CU-08 Ver la ficha de una mascota"])
        cu22(["CU-22 Ver el perfil público de un refugio"])
    end

    subgraph cuenta ["Con cuenta"]
        cu03(["CU-03 Iniciar sesión"])
        cu26(["CU-26 Ver mis notificaciones"])
        ex1(["Gestionar mi cuenta"])
        cu05(["CU-05 Recuperar contraseña"])
        cu27(["CU-27 Denunciar una publicación"])
    end

    visitante --- cu01
    visitante --- cu02
    visitante --- cu07
    visitante --- cu08
    visitante --- cu22
    usuario --- cu03
    usuario --- cu26
    usuario --- ex1
    usuario --- cu05
    usuario --- cu27

    classDef opcional stroke-dasharray: 6 4,color:#777777
    classDef extra fill:#e3eef9,stroke:#24609e
    class cu05,cu27 opcional
    class ex1 extra
```

### Adoptante

```mermaid
flowchart LR
    adoptante(["👤 Adoptante"])

    subgraph M1 ["M1 · Usuarios"]
        cu04(["CU-04 Completar y editar perfil de adoptante"])
    end
    subgraph M2 ["M2 · Mascotas"]
        cu11(["CU-11 Marcar mascota como favorita"])
    end
    subgraph M3 ["M3 · Solicitudes"]
        cu13(["CU-13 Enviar una solicitud"])
        cu14(["CU-14 Ver mis solicitudes y su estado"])
        cu15(["CU-15 Cancelar mi solicitud"])
        compat(["Calcular la compatibilidad"])
    end

    adoptante --- cu04
    adoptante --- cu13
    adoptante --- cu14
    adoptante --- cu15
    adoptante --- cu11
    cu13 -.->|requiere| cu04
    cu13 -.->|incluye| compat
    cu14 -.->|incluye| compat

    classDef opcional stroke-dasharray: 6 4,color:#777777
    classDef extra fill:#e3eef9,stroke:#24609e
    class cu11 opcional
    class compat extra
```

### Refugio

```mermaid
flowchart LR
    refugio(["🏠 Refugio"])

    subgraph M2 ["M2 · Mascotas"]
        cu06(["CU-06 Publicar una mascota"])
        cu09(["CU-09 Editar una mascota"])
        cu10(["CU-10 Dar de baja una mascota"])
    end
    subgraph M3 ["M3 · Solicitudes"]
        cu12(["CU-12 Definir el cuestionario"])
        cu16(["CU-16 Tomar una solicitud para revisión"])
        cu17(["CU-17 Agendar entrevista"])
        cu18(["CU-18 Aprobar una solicitud"])
        cu19(["CU-19 Rechazar una solicitud"])
        cu20(["CU-20 Registrar la entrega"])
    end
    subgraph M4 ["M4 · Refugios"]
        cu23(["CU-23 Panel del refugio"])
    end

    refugio --- cu23
    refugio --- cu06
    refugio --- cu09
    refugio --- cu10
    refugio --- cu12
    refugio --- cu16
    refugio --- cu17
    refugio --- cu18
    refugio --- cu19
    refugio --- cu20
    cu18 -.->|incluye: rechaza las demás| cu19
```

### Administrador y Sistema

```mermaid
flowchart LR
    admin(["🛡️ Administrador"])
    sistema(["⏱️ Sistema"])

    subgraph M1 ["M1 · Usuarios"]
        ex2(["Administrar cuentas"])
    end
    subgraph M3 ["M3 · Solicitudes"]
        cu21(["CU-21 Expirar solicitudes vencidas"])
    end
    subgraph M4 ["M4 · Refugios"]
        cu24(["CU-24 Verificar o rechazar un refugio"])
    end
    subgraph M5 ["M5 · Notificaciones y administración"]
        cu25(["CU-25 Notificar cambio de estado"])
        cu28(["CU-28 Dashboard de métricas"])
    end

    admin --- cu24
    admin --- ex2
    admin --- cu28
    sistema --- cu21
    sistema --- cu25
    cu21 -.->|dispara| cu25

    classDef opcional stroke-dasharray: 6 4,color:#777777
    classDef extra fill:#e3eef9,stroke:#24609e
    class cu28 opcional
    class ex2 extra
```

CU-25 no tiene pantalla propia: se dispara solo cada vez que una solicitud cambia de estado (CU-13 a
CU-21), y el aviso se ve en CU-26.

## Todos los casos de uso

| CU | Caso de uso | Actor | Prioridad | Estado | Endpoint | Pantalla del front |
| --- | --- | --- | --- | --- | --- | --- |
| CU-01 | Registrarse como adoptante | Visitante | MVP | Hecho | `POST /api/v1/auth/registro/adoptante` | Crear cuenta → "Quiero adoptar" |
| CU-02 | Registrarse como refugio | Visitante | MVP | Hecho | `POST /api/v1/auth/registro/refugio` | Crear cuenta → "Soy un refugio" |
| CU-03 | Iniciar sesión | Adoptante, Refugio, Admin | MVP | Hecho | `POST /api/v1/auth/login` | Ingresar |
| CU-04 | Completar y editar perfil de adoptante | Adoptante | MVP | Hecho | `GET` y `PUT /api/v1/usuarios/yo/perfil` | Mi perfil |
| CU-05 | Recuperar contraseña | Usuario | Opcional | No se hizo | — | — |
| CU-06 | Publicar una mascota | Refugio verificado | MVP | Hecho | `POST /api/v1/mascotas` | Panel → Publicar mascota |
| CU-07 | Buscar y filtrar mascotas | Visitante | MVP | Hecho | `GET /api/v1/mascotas` | Catálogo (inicio) |
| CU-08 | Ver la ficha de una mascota | Visitante | MVP | Hecho | `GET /api/v1/mascotas/{id}` | Ficha de la mascota |
| CU-09 | Editar una mascota publicada | Refugio dueño | MVP | Hecho | `PUT /api/v1/mascotas/{id}` | Panel → Editar |
| CU-10 | Dar de baja una mascota | Refugio dueño | MVP | Hecho | `DELETE /api/v1/mascotas/{id}` | Panel → Dar de baja |
| CU-11 | Marcar mascota como favorita | Adoptante | Opcional | No se hizo | — | — |
| CU-12 | Definir el cuestionario del refugio | Refugio | MVP | Hecho | `GET /api/v1/preguntas?refugioId=`, `GET /api/v1/preguntas/mias`, `POST /api/v1/preguntas`, `PUT` y `DELETE /api/v1/preguntas/{id}` | Cuestionario |
| CU-13 | Enviar una solicitud de adopción | Adoptante | MVP | Hecho | `POST /api/v1/solicitudes` | Ficha → "Quiero adoptar a…" |
| CU-14 | Ver mis solicitudes y su estado | Adoptante | MVP | Hecho | `GET /api/v1/solicitudes/mias`, `GET /api/v1/solicitudes/{id}` | Mis solicitudes → detalle |
| CU-15 | Cancelar mi solicitud | Adoptante | MVP | Hecho | `POST /api/v1/solicitudes/{id}/cancelar` | Detalle → Cancelar solicitud |
| CU-16 | Tomar una solicitud para revisión | Refugio dueño | MVP | Hecho | `POST /api/v1/solicitudes/{id}/revisar` | Detalle → Tomar en revisión |
| CU-17 | Agendar entrevista | Refugio dueño | MVP | Hecho | `POST /api/v1/solicitudes/{id}/entrevista` (el resultado, con `PUT`) | Detalle → Agendar entrevista y Registrar resultado |
| CU-18 | Aprobar una solicitud | Refugio dueño | MVP | Hecho | `POST /api/v1/solicitudes/{id}/aprobar` | Detalle → Aprobar solicitud |
| CU-19 | Rechazar una solicitud | Refugio dueño | MVP | Hecho | `POST /api/v1/solicitudes/{id}/rechazar` | Detalle → Rechazar solicitud |
| CU-20 | Registrar la entrega | Refugio dueño | MVP | Hecho | `POST /api/v1/solicitudes/{id}/entregar` | Detalle → Registrar entrega |
| CU-21 | Expirar solicitudes vencidas | Sistema | MVP | Hecho | Tarea programada diaria (`ExpiracionSolicitudesService`) | — |
| CU-22 | Ver el perfil público de un refugio | Visitante | MVP | Hecho | `GET /api/v1/refugios/{id}` | Perfil del refugio |
| CU-23 | Panel del refugio: mis mascotas y solicitudes | Refugio | MVP | Hecho | `GET /api/v1/refugios/mi-perfil`, `GET /api/v1/mascotas?refugioId=&soloDisponibles=false`, `GET /api/v1/solicitudes/recibidas` | Panel y Solicitudes |
| CU-24 | Verificar o rechazar un refugio | Administrador | MVP | Hecho | `GET /api/v1/admin/refugios/pendientes`, `PATCH /api/v1/admin/refugios/{id}/verificar` y `/rechazar` | Refugios (admin) |
| CU-25 | Notificar cambio de estado de solicitud | Sistema | MVP | Hecho | Evento `SolicitudEstadoCambiadoEvent` → `NotificacionService` | Campanita del encabezado |
| CU-26 | Ver mis notificaciones | Usuario | MVP | Hecho | `GET /api/v1/notificaciones`, `GET /api/v1/notificaciones/no-leidas/cantidad`, `PATCH /api/v1/notificaciones/{id}/leida`, `PATCH /api/v1/notificaciones/marcar-todas-leidas`, `DELETE /api/v1/notificaciones/{id}` | Notificaciones |
| CU-27 | Denunciar una publicación | Usuario | Opcional | No se hizo | — | — |
| CU-28 | Dashboard de métricas | Administrador | Opcional | No se hizo | — | — |

### Extras

| Caso de uso | Actor | Endpoint | Pantalla del front | Por qué se agregó |
| --- | --- | --- | --- | --- |
| Gestionar mi cuenta | Usuario | `GET` y `PUT /api/v1/usuarios/yo`, `PUT /api/v1/usuarios/yo/password` | Mi cuenta | Cambiar el nombre, el teléfono y la contraseña sin depender del administrador |
| Administrar cuentas | Administrador | `GET /api/v1/admin/usuarios`, `POST /api/v1/admin/usuarios/{id}/desactivar` y `/reactivar` | Usuarios (admin) | Poder bloquear una cuenta sin borrarla |
| Calcular la compatibilidad | Sistema | Viene en `GET /api/v1/solicitudes/{id}` | Detalle de la solicitud | El enunciado pide un "algoritmo de matching simple y explicable": ayuda al refugio a decidir |

## Cómo quedó unificada la numeración

Cuando se armó cada módulo se usaron algunos números distintos de los del enunciado. Ahora el código
(comentarios y Swagger) y esta documentación usan los del enunciado:

| Antes | Ahora |
| --- | --- |
| CU-05 "Gestionar mi cuenta" | Extra. En el enunciado, CU-05 es "Recuperar contraseña" (opcional, no se hizo) |
| CU-15 "Listar solicitudes recibidas" | Parte de CU-23, el panel del refugio |
| CU-16 "Ver el detalle de una solicitud" | Parte de CU-14 (adoptante) y de CU-23 (refugio). CU-16 queda solo para "Tomar para revisión" |
| CU-18 "Aprobar o rechazar" | CU-18 es aprobar y CU-19 es rechazar |
| CU-19 "Cancelar solicitud" | CU-15 "Cancelar mi solicitud". Cuando el refugio cancela una aprobada es el flujo alternativo de CU-20 |
| CU-22 y CU-23 en `refugioService` (pendientes y verificar) | CU-24, igual que rechazar |
| Reglas 5 y 6 en M3 (edad y preguntas obligatorias) | Regla 4 (perfil completo y mayor de 18) y regla 5 (preguntas obligatorias) |

## Reglas de negocio y dónde se controlan

Las quince reglas del enunciado. La tercera columna dice qué clase la hace cumplir y la cuarta, qué
test la prueba.

| Regla | Qué dice | Dónde se controla | Test |
| --- | --- | --- | --- |
| 1 | Solo se puede solicitar una mascota `DISPONIBLE` | `Solicitud.crear` (`MascotaNoDisponibleException`, 409) | `CrearSolicitudTests.regla1…` |
| 2 | Una sola solicitud activa por adoptante y mascota | `SolicitudService.crear` + índice único parcial `uq_solicitud_activa_por_mascota` | `CrearSolicitudTests.regla2…` |
| 3 | Máximo 3 solicitudes activas por adoptante | `SolicitudService.crear` (`LimiteSolicitudesActivasException`, 409) | `CrearSolicitudTests.regla3…` |
| 4 | Perfil completo y mayor de 18 para solicitar | `PerfilAdoptanteService.exigirPerfilCompleto` y `SolicitudService.crear` (`AdoptanteMenorDeEdadException`) | `CrearSolicitudTests.regla4…` |
| 5 | Todas las preguntas obligatorias respondidas | `SolicitudService.registrarRespuestas` y `Solicitud.agregarRespuesta` (valida el tipo de respuesta) | `CrearSolicitudTests.regla5…` |
| 6 | Solo el refugio dueño revisa, aprueba o rechaza | `SolicitudService.buscarDelRefugio` (`AccesoDenegadoException`, 403) | `FlujoSolicitudTests.listadosYPermisosDeAcceso` |
| 7 | Aprobar reserva la mascota y rechaza las demás activas | `Solicitud.aprobar`, `SolicitudService.aprobar` (una transacción) + índice `uq_una_aprobada_por_mascota` | `FlujoSolicitudTests.aprobarUnaSolicitudReservaLaMascotaYRechazaCompetidoras` |
| 8 | La entrega completa la solicitud, adopta la mascota y crea la `Adopcion` | `Solicitud.completar` y `SolicitudService.registrarEntrega` | `FlujoSolicitudTests.circuitoCompletoConEntrevistaYEntregaMarcaMascotaAdoptada` |
| 9 | Cancelar una aprobada libera la mascota | `Solicitud.cancelar` (`mascota.liberar()`) | `FlujoSolicitudTests.cancelarSolicitudAprobadaLiberaMascota…` |
| 10 | Todo rechazo lleva motivo | `RechazarSolicitudRequest` (`@NotBlank`), `Solicitud.rechazar` y el `CHECK` `ck_solicitudes_rechazo_con_motivo` | `FlujoSolicitudTests.rechazarSinMotivoResponde400YConMotivoDejaEstadoRechazada` |
| 11 | Un refugio no verificado no publica | `MascotaService.publicar` (`refugio.puedePublicar()`, `RefugioNoVerificadoException`) | `PublicarMascotaTests.unRefugioPendienteNoPuedePublicar` |
| 12 | Una mascota no se borra: se da de baja y se cancelan sus solicitudes activas | `Mascota.darDeBaja` + evento `MascotaDadaDeBajaEvent` → `SolicitudService.alDarDeBajaMascota` | `FlujoSolicitudTests.darDeBajaMascotaCancelaSolicitudesActivasSinError` |
| 13 | Al menos una foto y las tres respuestas de salud | `DatosMascotaRequest` (validaciones), `Mascota.aplicar` (`MascotaSinFotoException`) y columnas `NOT NULL` | `PublicarMascotaTests` |
| 14 | Una solicitud `ENVIADA` 30 días sin tomar vence sola | `ExpiracionSolicitudesService.expirarVencidas` (`@Scheduled`, todos los días a las 3) | `FlujoSolicitudTests.expiraSolicitudesEnviadasDeMasDe30DiasYNoTocaEnRevision` |
| 15 | Todo cambio de estado genera un aviso | `NotificacionService.alCambiarEstadoSolicitud` escucha `SolicitudEstadoCambiadoEvent`. Le avisa a la otra parte: al adoptante, o al refugio si el cambio lo hizo el adoptante | `AvisosDelFlujoTests`, `NotificacionesTests` |

## Los tres casos de uso detallados

El enunciado pide detallar estos tres porque concentran casi toda la complejidad del sistema.

### CU-13 · Enviar una solicitud de adopción

| | |
| --- | --- |
| **Actor** | Adoptante con sesión iniciada |
| **Precondiciones** | Tiene el perfil completo (CU-04) y es mayor de 18. La mascota está `DISPONIBLE` |
| **Postcondiciones** | Queda una solicitud `ENVIADA` con sus respuestas y el refugio recibe el aviso "Recibiste una nueva solicitud de adopción para…" |

**Flujo principal**

1. El adoptante abre la ficha de la mascota y elige "Quiero adoptar a…".
2. El sistema le muestra el cuestionario de ese refugio, con cada pregunta según su tipo (texto, sí/no o número).
3. El adoptante responde y envía.
4. El sistema valida las reglas 1 a 5.
5. El sistema crea la solicitud en estado `ENVIADA`, calcula la compatibilidad y le avisa al refugio.
6. El adoptante ve el detalle de su solicitud con el avance por etapas y el porcentaje de compatibilidad.

**Flujos alternativos**

- **1a. No inició sesión:** el sistema lo manda a Ingresar y, después de entrar, lo devuelve a la solicitud.
- **2a. No completó el perfil:** el sistema le pide completarlo y, al guardar, lo devuelve a la solicitud.
- **3a. Falta una pregunta obligatoria:** la pantalla no deja enviar y marca la pregunta. Si el pedido llega igual a la API, responde 409.
- **4a. Ya tiene una solicitud activa por esa mascota:** 409, "Ya tenés una solicitud activa para esta mascota" (regla 2).
- **4b. Ya tiene 3 solicitudes activas:** 409, "No podés tener más de 3 solicitudes activas al mismo tiempo" (regla 3).
- **4c. Es menor de 18:** 409 (regla 4).
- **4d. La mascota dejó de estar disponible mientras completaba el cuestionario:** 409 (regla 1).

**En el código:** `SolicitudController.crear` → `SolicitudService.crear` → `Solicitud.crear` y
`Solicitud.agregarRespuesta`. Pantalla `paginas/adoptante/Solicitar.tsx`. Tests: `CrearSolicitudTests`.

### CU-18 · Aprobar una solicitud

| | |
| --- | --- |
| **Actor** | Refugio dueño de la mascota |
| **Precondiciones** | La solicitud está en `ENTREVISTA`, o en `EN_REVISION` si el refugio decide saltear la entrevista |
| **Postcondiciones** | La solicitud queda `APROBADA`, la mascota `RESERVADA` y las demás solicitudes activas por esa mascota, `RECHAZADA` con motivo "Otra solicitud fue aprobada". Cada adoptante recibe su aviso |

**Flujo principal**

1. El refugio abre la solicitud desde su panel y elige "Aprobar solicitud".
2. El sistema le avisa qué va a pasar y le pide confirmar.
3. El sistema cambia la solicitud a `APROBADA` y registra la fecha de la decisión.
4. El sistema cambia la mascota a `RESERVADA`.
5. El sistema rechaza todas las demás solicitudes activas de esa mascota, con motivo "Otra solicitud fue aprobada".
6. Después de guardar todo, el sistema le avisa al adoptante aprobado y a cada uno de los rechazados.

**Flujos alternativos**

- **3a. La solicitud está en un estado que no se puede aprobar** (por ejemplo, `ENVIADA`): 409. La transición la rechaza el propio modelo (`TransicionSolicitudInvalidaException`), no un `if` en el controller.
- **3b. La mascota es de otro refugio:** 403 (regla 6).
- **3c. Dos aprobaciones al mismo tiempo para la misma mascota:** el índice único parcial `uq_una_aprobada_por_mascota` hace fallar a la segunda.

**Atomicidad:** los pasos 3 a 5 son una sola transacción (`@Transactional` en `SolicitudService.aprobar`).
Si falla el paso 5, no queda la mascota reservada. Los avisos (paso 6) se crean recién cuando esa
transacción se confirmó, así nunca se avisa algo que después se deshizo.

**En el código:** `SolicitudController.aprobar` → `SolicitudService.aprobar` → `Solicitud.aprobar` →
`Mascota.reservar`. Pantalla `paginas/DetalleSolicitud.tsx`. Tests:
`FlujoSolicitudTests.aprobarUnaSolicitudReservaLaMascotaYRechazaCompetidoras` y `AvisosDelFlujoTests`.

### CU-20 · Registrar la entrega

| | |
| --- | --- |
| **Actor** | Refugio dueño de la mascota |
| **Precondiciones** | La solicitud está `APROBADA` |
| **Postcondiciones** | La solicitud queda `COMPLETADA`, la mascota `ADOPTADA`, se crea el registro de `Adopcion` y el adoptante recibe el aviso "Se concretó la adopción de…" |

**Flujo principal**

1. El refugio abre la solicitud aprobada y elige "Registrar entrega".
2. Carga la fecha de entrega (por defecto, hoy) y observaciones opcionales.
3. El sistema pasa la solicitud a `COMPLETADA` y la mascota a `ADOPTADA`.
4. El sistema crea el registro de `Adopcion`.
5. El sistema le avisa al adoptante.

**Flujo alternativo**

- **1a. La adopción se cae antes de la entrega:** el refugio elige "Cancelar la adopción". La
  solicitud pasa a `CANCELADA` y la mascota vuelve a `DISPONIBLE`, lista para nuevas solicitudes
  (regla 9).

**En el código:** `SolicitudController.registrarEntrega` → `SolicitudService.registrarEntrega` →
`Solicitud.completar` → `Mascota.marcarAdoptada`. Tests:
`FlujoSolicitudTests.circuitoCompletoConEntrevistaYEntregaMarcaMascotaAdoptada`.
