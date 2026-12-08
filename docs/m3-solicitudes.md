# M3 · Solicitudes de adopción

El núcleo del sistema: cuestionario personalizado de cada refugio, envío y evaluación de
solicitudes, cálculo de compatibilidad, entrevistas, decisión con reserva atómica de la mascota,
entrega final y expiración automática. Código en
`backend/src/main/java/com/adoptar/solicitudes`.
Tablas: `preguntas`, `solicitudes`, `respuestas`, `entrevistas` y `adopciones`.

## Casos de uso

| CU | Nombre | Actor | Endpoint |
| --- | --- | --- | --- |
| CU-12 | Gestionar cuestionario de adopción | Refugio / Autenticado (consulta) | `GET /api/v1/preguntas?refugioId=`, `GET /api/v1/preguntas/mias`, `POST /api/v1/preguntas`, `PUT` y `DELETE /api/v1/preguntas/{id}` |
| CU-13 | Enviar solicitud de adopción | Adoptante | `POST /api/v1/solicitudes` |
| CU-14 | Listar mis solicitudes | Adoptante | `GET /api/v1/solicitudes/mias` |
| CU-15 | Listar solicitudes recibidas | Refugio | `GET /api/v1/solicitudes/recibidas` |
| CU-16 | Ver detalle y tomar en revisión | Adoptante, Refugio, Admin / Refugio | `GET /api/v1/solicitudes/{id}`, `POST /api/v1/solicitudes/{id}/revisar` |
| CU-17 | Agendar entrevista y registrar resultado | Refugio | `POST` y `PUT /api/v1/solicitudes/{id}/entrevista` |
| CU-18 | Aprobar o rechazar solicitud | Refugio | `POST /api/v1/solicitudes/{id}/aprobar`, `POST /api/v1/solicitudes/{id}/rechazar` |
| CU-19 | Cancelar solicitud | Adoptante / Refugio (si `APROBADA`) | `POST /api/v1/solicitudes/{id}/cancelar` |
| CU-20 | Registrar entrega de mascota | Refugio | `POST /api/v1/solicitudes/{id}/entregar` |
| CU-21 | Expirar solicitudes sin revisión (30 días) | Sistema (tarea programada) | `ExpiracionSolicitudesService.expirarVencidas` |

```mermaid
flowchart LR
    adoptante(["👤 Adoptante"])
    refugio(["🏠 Refugio"])
    admin(["🛡️ Admin"])
    sistema(["⏱️ Sistema"])

    subgraph M3 ["M3 · Solicitudes de adopción"]
        cu12(["CU-12 Gestionar cuestionario"])
        cu13(["CU-13 Enviar solicitud"])
        cu14(["CU-14 Listar mis solicitudes"])
        cu15(["CU-15 Listar solicitudes recibidas"])
        cu16a(["CU-16 Ver detalle de solicitud"])
        cu16b(["CU-16 Tomar en revisión"])
        cu17(["CU-17 Agendar y evaluar entrevista"])
        cu18(["CU-18 Aprobar o rechazar solicitud"])
        cu19(["CU-19 Cancelar solicitud"])
        cu20(["CU-20 Registrar entrega"])
        cu21(["CU-21 Expirar solicitudes vencidas"])
    end

    adoptante --- cu13
    adoptante --- cu14
    adoptante --- cu16a
    adoptante --- cu19

    refugio --- cu12
    refugio --- cu15
    refugio --- cu16a
    refugio --- cu16b
    refugio --- cu17
    refugio --- cu18
    refugio --- cu19
    refugio --- cu20

    admin --- cu16a
    sistema --- cu21
```

## Diagrama de clases del dominio

```mermaid
classDiagram
    direction LR

    class EntidadAuditada {
        <<abstract>>
        Instant createdAt
        Instant updatedAt
    }

    class Pregunta {
        Long id
        Long refugioId
        String texto
        TipoPregunta tipo
        boolean obligatoria
        short orden
        boolean activa
        +crear(refugioId, texto, tipo, obligatoria, orden)$ Pregunta
        +actualizar(texto, tipo, obligatoria, orden)
        +desactivar()
        +perteneceA(refugioId) boolean
    }

    class Solicitud {
        Long id
        Mascota mascota
        Long adoptanteId
        EstadoSolicitud estado
        String motivoRechazo
        Instant fechaDecision
        +crear(mascota, adoptanteId)$ Solicitud
        +agregarRespuesta(pregunta, valor)
        +tomarEnRevision()
        +pasarAEntrevista()
        +aprobar()
        +rechazar(motivo)
        +cancelar()
        +cancelarPorBajaDeMascota()
        +completar()
        +expirar()
    }

    class Respuesta {
        Long id
        Solicitud solicitud
        Pregunta pregunta
        String valor
    }

    class Entrevista {
        Long id
        Solicitud solicitud
        Instant fecha
        ModalidadEntrevista modalidad
        String notas
        ResultadoEntrevista resultado
        +agendar(solicitud, fecha, modalidad, notas)$ Entrevista
        +registrarResultado(resultado, notas)
    }

    class Adopcion {
        Long id
        Solicitud solicitud
        LocalDate fechaEntrega
        String observaciones
        +registrar(solicitud, fechaEntrega, observaciones)$ Adopcion
    }

    class EstadoSolicitud {
        <<enumeration>>
        ENVIADA
        EN_REVISION
        ENTREVISTA
        APROBADA
        COMPLETADA
        RECHAZADA
        CANCELADA
        EXPIRADA
        +siguientes() Set~EstadoSolicitud~
        +puedePasarA(destino) boolean
        +esActiva() boolean
        +esFinal() boolean
    }

    class TipoPregunta {
        <<enumeration>>
        TEXTO
        SI_NO
        NUMERO
        +esValorValido(valor) boolean
    }

    class EvaluadorCompatibilidad {
        +evaluar(adoptante, mascota) EvaluacionCompatibilidad
    }

    class CriterioCompatibilidad {
        <<interface>>
        +evaluar(adoptante, mascota) ResultadoCriterio
    }

    EntidadAuditada <|-- Pregunta
    EntidadAuditada <|-- Solicitud
    EntidadAuditada <|-- Respuesta
    EntidadAuditada <|-- Entrevista
    EntidadAuditada <|-- Adopcion

    Pregunta --> TipoPregunta
    Solicitud --> EstadoSolicitud
    Solicitud "1" *-- "*" Respuesta : contiene
    Respuesta "*" --> "1" Pregunta : responde
    Solicitud "1" -- "0..1" Entrevista : agenda
    Solicitud "1" -- "0..1" Adopcion : concreta
    EvaluadorCompatibilidad o-- "*" CriterioCompatibilidad : estrategia
```

Capas del módulo, de afuera hacia adentro:

| Capa | Clases |
| --- | --- |
| Controller | `CuestionarioController`, `SolicitudController`, `ControlRol` |
| Service | `CuestionarioService`, `SolicitudService`, `ExpiracionSolicitudesService` |
| Repository | `PreguntaRepository`, `SolicitudRepository`, `EntrevistaRepository`, `AdopcionRepository` |
| Dominio | `Solicitud`, `EstadoSolicitud`, `Pregunta`, `TipoPregunta`, `Respuesta`, `Entrevista`, `ModalidadEntrevista`, `ResultadoEntrevista`, `Adopcion`, `SolicitudEstadoCambiadoEvent`, paquete `compatibilidad` y excepciones de negocio |

## Ciclo de vida de la solicitud

```mermaid
stateDiagram-v2
    [*] --> ENVIADA: CU-13 enviar solicitud
    ENVIADA --> EN_REVISION: CU-16 refugio la toma
    ENVIADA --> RECHAZADA: CU-18 rechazo directo o por otra aprobada (Regla 7)
    ENVIADA --> EXPIRADA: CU-21 30 días sin revisión
    ENVIADA --> CANCELADA: adoptante cancela o baja de mascota (Regla 12)

    EN_REVISION --> ENTREVISTA: CU-17 agendar entrevista
    EN_REVISION --> APROBADA: CU-18 aprobación sin entrevista
    EN_REVISION --> RECHAZADA: CU-18 rechazo con motivo (o por otra aprobada)
    EN_REVISION --> CANCELADA: adoptante cancela o baja de mascota (Regla 12)

    ENTREVISTA --> APROBADA: CU-18 aprobación
    ENTREVISTA --> RECHAZADA: CU-18 rechazo con motivo (o por otra aprobada)
    ENTREVISTA --> CANCELADA: adoptante cancela o baja de mascota (Regla 12)

    APROBADA --> COMPLETADA: CU-20 registrar entrega
    APROBADA --> CANCELADA: CU-19 se cayó la adopción o baja de mascota (Regla 12)

    COMPLETADA --> [*]
    RECHAZADA --> [*]
    CANCELADA --> [*]
    EXPIRADA --> [*]
```

## Reglas de negocio y dónde se controlan

| Regla | Dónde |
| --- | --- |
| Regla 1: solo se pueden solicitar mascotas en estado `DISPONIBLE` | `Solicitud.crear` (`MascotaNoDisponibleException`, HTTP 409) |
| Regla 2: máximo una solicitud activa por adoptante y mascota | `SolicitudService.crear` (`SolicitudDuplicadaException`) + índice único parcial `uq_solicitud_activa_por_mascota` |
| Regla 3: máximo 3 solicitudes activas simultáneas por adoptante | `SolicitudService.crear` (`LimiteSolicitudesActivasException`, HTTP 409) |
| Regla 4: el adoptante debe tener su perfil completo | `PerfilAdoptanteService.exigirPerfilCompleto` llamado desde `SolicitudService.crear` |
| Regla 5: el adoptante debe ser mayor de 18 años | `SolicitudService.crear` (`AdoptanteMenorDeEdadException`, HTTP 409) |
| Regla 6: respuestas completas a preguntas obligatorias activas y formato válido según `TipoPregunta` | `SolicitudService.registrarRespuestas` (`PreguntasObligatoriasIncompletasException`) y `Solicitud.agregarRespuesta` (`RespuestaInvalidaException`) |
| Regla 7: aprobar una solicitud reserva la mascota (`RESERVADA`) y rechaza automáticamente las competidoras activas (`"Otra solicitud fue aprobada"`) | `Solicitud.aprobar`, `SolicitudService.aprobar` e índice único parcial `uq_una_aprobada_por_mascota` |
| Regla 8: registrar la entrega completa la solicitud (`COMPLETADA`), crea `Adopcion` y marca la mascota `ADOPTADA` | `Solicitud.completar` y `SolicitudService.registrarEntrega` |
| Regla 9: cancelar una solicitud `APROBADA` (por adoptante o refugio) libera la mascota a `DISPONIBLE`; un refugio no puede cancelar en otros estados | `SolicitudService.cancelar` (403 si no corresponde) y `Solicitud.cancelar` (`mascota.liberar()`) |
| Regla 10: todo rechazo exige motivo no vacío | `RechazarSolicitudRequest` (`@NotBlank`, HTTP 400), `Solicitud.rechazar` (`MotivoRechazoObligatorioException`) y `ck_solicitudes_rechazo_con_motivo` |
| Regla 12: la baja de una mascota cancela automáticamente sus solicitudes activas sin liberar la mascota (`NO_DISPONIBLE`) | `SolicitudService.alDarDeBajaMascota` (`@EventListener`) y `Solicitud.cancelarPorBajaDeMascota` |

## Decisiones de diseño

- **Patrón State en `EstadoSolicitud`.** Cada constante del enum define `siguientes()` con las
  transiciones válidas y los estados finales devuelven un conjunto vacío. `Solicitud` concentra
  todos los cambios de estado y valida contra `puedePasarA(...)`, evitando transiciones ilegales
  tanto desde la API como desde procesos internos.
- **Patrón Strategy para compatibilidad.** `EvaluadorCompatibilidad` recibe por inyección de Spring
  la lista de implementaciones de `CriterioCompatibilidad` (`CriterioEspacioPorTamanio`,
  `CriterioUbicacion` y `CriterioConvivencia`) y calcula el puntaje agregado y porcentaje sobre 100.
  Agregar un nuevo criterio no requiere modificar el servicio ni los existentes.
- **Patrón Observer con eventos de Spring.** `SolicitudService` y `ExpiracionSolicitudesService`
  emiten `SolicitudEstadoCambiadoEvent` mediante `ApplicationEventPublisher` ante cada cambio de
  estado; a su vez, `SolicitudService.alDarDeBajaMascota` escucha `MascotaDadaDeBajaEvent` (de M2)
  con `@EventListener` dentro de la misma transacción para cancelar solicitudes activas sin acoplar
  M2 con los repositorios de M3.
- **Baja lógica de preguntas.** `DELETE /api/v1/preguntas/{id}` marca `activa = false` en lugar
  de borrar la fila, preservando la integridad referencial de las `respuestas` enviadas en
  solicitudes históricas mientras deja de exigir la pregunta en solicitudes nuevas.
- **Transacción atómica al aprobar.** `SolicitudService.aprobar` corre bajo `@Transactional`:
  aprueba la solicitud elegida, reserva la mascota e itera sobre las solicitudes activas
  competidoras (incluidas las que están en `ENVIADA`, `EN_REVISION` y `ENTREVISTA`) para
  rechazarlas en la misma transacción. En PostgreSQL, el índice parcial
  `uq_una_aprobada_por_mascota` garantiza la unicidad incluso ante concurrencia.
- **Expiración automática con `@Scheduled`.** `ExpiracionSolicitudesService.expirarVencidas` se
  ejecuta todos los días a las 03:00 hs (`@Scheduled(cron = "0 0 3 * * *")`, habilitado en
  `AdoptarApplication` con `@EnableScheduling`) y pasa a `EXPIRADA` únicamente las solicitudes en
  estado `ENVIADA` creadas hace más de 30 días, sin afectar las que el refugio ya tomó en
  revisión.

## Cómo interactúa con los otros módulos

- **M1 · Usuarios y acceso:** `SolicitudService` consulta a `PerfilAdoptanteService` para exigir
  perfil completo (`exigirPerfilCompleto`) y obtener los datos del adoptante (`obtener`) usados en
  la validación de mayoría de edad y en el cálculo de compatibilidad. Los controllers extraen el id
  y rol del usuario desde el JWT mediante `ControlRol`.
- **M2 · Catálogo de mascotas:** `SolicitudService` obtiene la entidad `Mascota` a través de
  `MascotaService.obtener`, delega en ella los cambios de estado (`reservar`, `liberar`,
  `marcarAdoptada`) y reacciona al evento `MascotaDadaDeBajaEvent` publicado por M2 al dar de
  baja una mascota.
- **M4 · Refugios:** `CuestionarioService` valida la existencia del refugio mediante
  `refugioService.obtener(refugioId)` antes de listar preguntas activas o crear nuevas.
- **M5 · Notificaciones:** Cada cambio de estado en M3 publica
  `com.adoptar.solicitudes.dominio.SolicitudEstadoCambiadoEvent` como evento de dominio para
  desacoplar la emisión de avisos. `NotificacionService` lo escucha después del commit: el estado
  nuevo define el tipo de aviso y el aviso le llega a la otra parte (si el cambio lo hizo el
  adoptante, al refugio; si no, al adoptante). La dependencia va en un solo sentido: M5 conoce a
  M3 y M3 no sabe que M5 existe. `AvisosDelFlujoTests` prueba la cadena de punta a punta.
