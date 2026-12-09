# Modelo del sistema

La vista de conjunto: cómo está organizado el código, el modelo de dominio de los cinco módulos,
los ciclos de vida, la base de datos y cómo se comunican los módulos en los flujos importantes. El
detalle de cada módulo (clases completas, endpoints, reglas) está en su propio documento:
[M1](m1-usuarios.md), [M2](m2-mascotas.md), [M3](m3-solicitudes.md), [M4](m4-refugios.md) y
[M5](m5-notificaciones.md).

## Arquitectura: módulos y capas

Es un **monolito modular**: una sola aplicación Spring Boot, con un paquete por módulo del
enunciado. Cada flecha llena significa "usa a"; las punteadas son eventos (el que publica no conoce
al que escucha).

```mermaid
flowchart TB
    front["🖥️ Frontend · React + Vite<br/>(sitio estático)"]

    subgraph backend ["Backend · Spring Boot (API REST /api/v1)"]
        direction TB
        config["config<br/>seguridad JWT, CORS, Swagger"]
        usuarios["M1 · usuarios"]
        mascotas["M2 · mascotas"]
        solicitudes["M3 · solicitudes"]
        refugios["M4 · refugios"]
        notificaciones["M5 · notificaciones"]
        shared["shared<br/>EntidadAuditada, errores"]
    end

    db[("PostgreSQL<br/>esquema con Flyway")]

    front -->|"HTTP + JSON, token en Authorization"| config
    mascotas --> refugios
    mascotas -->|"Pagina"| usuarios
    solicitudes --> mascotas
    solicitudes --> usuarios
    solicitudes --> refugios
    mascotas -. "MascotaDadaDeBajaEvent" .-> solicitudes
    solicitudes -. "SolicitudEstadoCambiadoEvent" .-> notificaciones
    backend --> db
```

Reglas que se respetan en todo el código:

- **Capas dentro de cada módulo:** Controller → Service → Repository → Dominio. Las flechas van en un
  solo sentido: una capa conoce a la de abajo y nunca a la de arriba.
- **Entre módulos se habla por services:** un módulo usa el service de otro (por ejemplo,
  `SolicitudService` llama a `MascotaService.obtener`), nunca su repository.
- **Sin ciclos:** `usuarios` y `refugios` no dependen de ningún otro módulo; `mascotas` usa
  `refugios`; `solicitudes` usa a los tres; `notificaciones` solo escucha eventos de `solicitudes`.
  Todos usan `shared`.
- **Eventos cuando el que avisa no tiene por qué conocer al que reacciona:** mascotas no sabe que
  existen las solicitudes, y solicitudes no sabe que existen las notificaciones (patrón Observer,
  ver [decisiones de diseño](decisiones-de-diseno.md#22-observer-eventos-de-dominio)).
- `Pagina<T>` (el formato de los listados paginados) está en `usuarios.dto` y lo usan los demás. Lo
  prolijo sería moverlo a `shared`: es la única dependencia "de más".

## Modelo de dominio

Las entidades de los cinco módulos y cómo se relacionan. Para no recargar el diagrama se muestran los
atributos que importan para entender el modelo y los métodos que cambian estado.

```mermaid
classDiagram
    direction LR

    namespace M1_Usuarios {
        class Usuario {
            Long id
            String email
            String nombre
            Rol rol
            boolean activo
            +desactivar()
            +reactivar()
        }
        class Adoptante {
            Long usuarioId
            LocalDate fechaNacimiento
            String provincia
            TipoVivienda tipoVivienda
            boolean tienePatio
            boolean otrasMascotas
        }
    }

    namespace M4_Refugios {
        class Refugio {
            Long usuarioId
            String razonSocial
            String cuit
            String provincia
            EstadoVerificacion estadoVerificacion
            +puedePublicar() boolean
        }
    }

    namespace M2_Mascotas {
        class Mascota {
            Long id
            Long refugioId
            String nombre
            Especie especie
            Tamanio tamanio
            EstadoMascota estado
            +publicar(refugioId, datos)$ Mascota
            +reservar()
            +marcarAdoptada()
            +liberar()
            +darDeBaja() boolean
        }
        class FotoMascota {
            String url
            short orden
        }
    }

    namespace M3_Solicitudes {
        class Solicitud {
            Long id
            Long adoptanteId
            EstadoSolicitud estado
            String motivoRechazo
            +crear(mascota, adoptanteId)$ Solicitud
            +tomarEnRevision()
            +pasarAEntrevista()
            +aprobar()
            +rechazar(motivo)
            +cancelar()
            +completar()
            +expirar()
        }
        class Pregunta {
            Long refugioId
            String texto
            TipoPregunta tipo
            boolean obligatoria
            boolean activa
        }
        class Respuesta {
            String valor
        }
        class Entrevista {
            Instant fecha
            ModalidadEntrevista modalidad
            ResultadoEntrevista resultado
        }
        class Adopcion {
            LocalDate fechaEntrega
            String observaciones
        }
    }

    namespace M5_Notificaciones {
        class Notificacion {
            Long usuarioId
            TipoNotificacion tipo
            String mensaje
            boolean leida
            +marcarComoLeida()
        }
    }

    Usuario "1" -- "0..1" Adoptante : perfil (mismo id)
    Usuario "1" -- "0..1" Refugio : ficha (mismo id)
    Refugio "1" -- "*" Mascota : publica
    Mascota "1" *-- "1..10" FotoMascota : fotos
    Refugio "1" -- "*" Pregunta : cuestionario
    Solicitud "*" --> "1" Mascota : por
    Solicitud "*" --> "1" Adoptante : de
    Solicitud "1" *-- "*" Respuesta : contiene
    Respuesta "*" --> "1" Pregunta : responde
    Solicitud "1" -- "0..1" Entrevista
    Solicitud "1" -- "0..1" Adopcion
    Notificacion "*" --> "1" Usuario : para
```

Cómo leerlo:

- **Todas las entidades heredan de `EntidadAuditada`** (`createdAt` y `updatedAt`, que completa
  Spring Data solo). No se dibujó para no llenar el diagrama de flechas.
- **Entre módulos, las referencias van por id** (`refugioId`, `adoptanteId`, `usuarioId`): así un
  módulo no carga las entidades de otro ni depende de su mapeo. La única excepción es
  `Solicitud → Mascota`, que es una relación JPA porque la solicitud cambia el estado de la mascota
  dentro de la misma transacción (aprobar la reserva, entregar la adopta).
- **Cuenta y perfil comparten el id:** el adoptante y el refugio usan como clave el id de su usuario.
  "Perfil completo" es que exista la fila en `adoptantes`.
- En el código la clase de M4 se llama `refugio` (en minúscula) y su enum `estadoverificacion`. En
  los diagramas van con mayúscula para que se lean como clases.

## Ciclos de vida

Los dos ciclos están acoplados: un cambio en la solicitud arrastra un cambio en la mascota. Cada
estado sabe a qué estados puede pasar (patrón State) y cualquier otra transición la rechaza el
propio modelo con una excepción.

### Solicitud

```mermaid
stateDiagram-v2
    [*] --> ENVIADA: CU-13 enviar
    ENVIADA --> EN_REVISION: CU-16 el refugio la toma
    ENVIADA --> RECHAZADA: CU-19 rechazo, o regla 7
    ENVIADA --> EXPIRADA: CU-21 30 días sin revisar (regla 14)
    ENVIADA --> CANCELADA: CU-15 el adoptante desiste, o regla 12

    EN_REVISION --> ENTREVISTA: CU-17 agendar entrevista
    EN_REVISION --> APROBADA: CU-18 aprobar sin entrevista
    EN_REVISION --> RECHAZADA: CU-19 rechazo, o regla 7
    EN_REVISION --> CANCELADA: CU-15, o regla 12

    ENTREVISTA --> APROBADA: CU-18 aprobar
    ENTREVISTA --> RECHAZADA: CU-19 rechazo, o regla 7
    ENTREVISTA --> CANCELADA: CU-15, o regla 12

    APROBADA --> COMPLETADA: CU-20 registrar entrega
    APROBADA --> CANCELADA: se cayó la adopción (regla 9), o regla 12

    COMPLETADA --> [*]
    RECHAZADA --> [*]
    CANCELADA --> [*]
    EXPIRADA --> [*]
```

"Regla 7" es el rechazo automático de las demás solicitudes cuando se aprueba una; "regla 12", la
cancelación automática cuando el refugio da de baja la mascota. Las activas son `ENVIADA`,
`EN_REVISION`, `ENTREVISTA` y `APROBADA`.

### Mascota

```mermaid
stateDiagram-v2
    [*] --> DISPONIBLE: CU-06 publicar
    DISPONIBLE --> RESERVADA: se aprueba una solicitud (regla 7)
    RESERVADA --> ADOPTADA: se registra la entrega (regla 8)
    RESERVADA --> DISPONIBLE: se cayó la adopción (regla 9)
    DISPONIBLE --> NO_DISPONIBLE: CU-10 baja del refugio (regla 12)
    RESERVADA --> NO_DISPONIBLE: CU-10 baja del refugio (regla 12)
    ADOPTADA --> [*]
    NO_DISPONIBLE --> [*]
```

### Verificación del refugio

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE: CU-02 se registra
    PENDIENTE --> VERIFICADO: CU-24 el admin lo verifica
    PENDIENTE --> RECHAZADO: CU-24 el admin lo rechaza
    VERIFICADO --> [*]
    RECHAZADO --> [*]
```

Solo un refugio `VERIFICADO` puede publicar (regla 11). En el código actual verificar y rechazar no
controlan el estado de partida: un refugio rechazado se puede volver a verificar (ver
[M4](m4-refugios.md#límites-conocidos)).

## Base de datos

El esquema real (columnas, restricciones e índices) está en
[`V1__esquema_inicial.sql`](../backend/src/main/resources/db/migration/V1__esquema_inicial.sql).
Todas las tablas tienen además `created_at` y `updated_at`.

```mermaid
erDiagram
    USUARIOS ||--o| ADOPTANTES : "perfil"
    USUARIOS ||--o| REFUGIOS : "ficha"
    USUARIOS ||--o{ NOTIFICACIONES : recibe
    REFUGIOS ||--o{ MASCOTAS : publica
    REFUGIOS ||--o{ PREGUNTAS : define
    MASCOTAS ||--o{ FOTOS_MASCOTA : tiene
    MASCOTAS ||--o{ SOLICITUDES : recibe
    ADOPTANTES ||--o{ SOLICITUDES : envia
    SOLICITUDES ||--o{ RESPUESTAS : contiene
    PREGUNTAS ||--o{ RESPUESTAS : "se responde en"
    SOLICITUDES ||--o| ENTREVISTAS : agenda
    SOLICITUDES ||--o| ADOPCIONES : concreta

    USUARIOS {
        bigint id PK
        varchar email UK "en minúsculas"
        varchar password_hash "BCrypt"
        varchar nombre
        varchar telefono
        varchar rol "ADOPTANTE, REFUGIO o ADMIN"
        boolean activo
    }
    ADOPTANTES {
        bigint usuario_id PK, FK
        date fecha_nacimiento
        varchar provincia
        varchar localidad
        varchar tipo_vivienda
        boolean tiene_patio
        boolean otras_mascotas
    }
    REFUGIOS {
        bigint usuario_id PK, FK
        varchar razon_social
        varchar cuit UK "30-12345678-9"
        text descripcion
        varchar direccion
        varchar provincia
        varchar localidad
        varchar estado_verificacion
    }
    MASCOTAS {
        bigint id PK
        bigint refugio_id FK
        varchar nombre
        varchar especie
        varchar raza
        varchar sexo
        varchar tamanio
        date fecha_nac_aprox
        boolean castrado
        boolean vacunado
        boolean desparasitado
        varchar provincia
        varchar localidad
        varchar estado
    }
    FOTOS_MASCOTA {
        bigint id PK
        bigint mascota_id FK
        varchar url
        smallint orden
    }
    PREGUNTAS {
        bigint id PK
        bigint refugio_id FK
        varchar texto
        varchar tipo "TEXTO, SI_NO o NUMERO"
        boolean obligatoria
        smallint orden
        boolean activa
    }
    SOLICITUDES {
        bigint id PK
        bigint mascota_id FK
        bigint adoptante_id FK
        varchar estado
        varchar motivo_rechazo
        timestamptz fecha_decision
    }
    RESPUESTAS {
        bigint id PK
        bigint solicitud_id FK
        bigint pregunta_id FK
        text valor
    }
    ENTREVISTAS {
        bigint id PK
        bigint solicitud_id FK, UK
        timestamptz fecha
        varchar modalidad
        text notas
        varchar resultado
    }
    ADOPCIONES {
        bigint id PK
        bigint solicitud_id FK, UK
        date fecha_entrega
        text observaciones
    }
    NOTIFICACIONES {
        bigint id PK
        bigint usuario_id FK
        varchar tipo
        varchar mensaje
        boolean leida
    }
```

La base también hace cumplir reglas, por si algo se escapara del código:

| Restricción | Qué asegura |
| --- | --- |
| `uq_solicitud_activa_por_mascota` (índice único parcial) | Regla 2: un adoptante no puede tener dos solicitudes activas por la misma mascota |
| `uq_una_aprobada_por_mascota` (índice único parcial) | Regla 7: una mascota no puede tener dos solicitudes aprobadas, ni con dos pedidos al mismo tiempo |
| `ck_solicitudes_rechazo_con_motivo` | Regla 10: una solicitud rechazada siempre tiene motivo |
| `castrado`, `vacunado` y `desparasitado` `NOT NULL` | Regla 13: las tres respuestas de salud son obligatorias |
| `ck_refugios_cuit_formato` y `uq_refugios_cuit` | CUIT con formato válido y sin repetir |
| `ck_usuarios_email_minusculas` y `uq_usuarios_email` | Un mail por cuenta, sin importar mayúsculas |
| `CHECK` de cada enum (`ck_mascotas_estado`, `ck_solicitudes_estado`, …) | Que no se guarde un valor que el código no conoce |

## Cómo se comunican los módulos

### CU-13 · Enviar una solicitud

```mermaid
sequenceDiagram
    autonumber
    actor A as Adoptante
    participant F as Frontend
    participant C as SolicitudController
    participant S as SolicitudService
    participant P as PerfilAdoptanteService (M1)
    participant M as MascotaService (M2)
    participant D as Solicitud (dominio)
    participant N as NotificacionService (M5)

    A->>F: completa el cuestionario y envía
    F->>C: POST /api/v1/solicitudes
    C->>S: crear(adoptanteId, pedido)
    S->>P: exigirPerfilCompleto() y obtener()
    Note over S: regla 4: perfil completo y mayor de 18
    S->>M: obtener(mascotaId)
    Note over S: reglas 2 y 3: duplicada y cupo de 3 activas
    S->>D: Solicitud.crear(mascota, adoptanteId)
    Note over D: regla 1: la mascota tiene que estar DISPONIBLE
    S->>D: agregarRespuesta(pregunta, valor) por cada una
    Note over S,D: regla 5: obligatorias y tipo de cada respuesta
    S->>S: guarda y publica SolicitudEstadoCambiadoEvent
    S-->>C: detalle con la compatibilidad
    C-->>F: 201 Created
    Note over S,N: recién cuando se confirma la transacción
    S--)N: alCambiarEstadoSolicitud(evento)
    N->>N: aviso SOLICITUD_RECIBIDA al refugio
```

### CU-18 · Aprobar una solicitud

```mermaid
sequenceDiagram
    autonumber
    actor R as Refugio
    participant C as SolicitudController
    participant S as SolicitudService
    participant D as Solicitud elegida
    participant M as Mascota
    participant O as Otras solicitudes activas
    participant N as NotificacionService (M5)

    R->>C: POST /api/v1/solicitudes/{id}/aprobar
    C->>S: aprobar(id, refugioId)
    Note over S: regla 6: la mascota tiene que ser de este refugio
    rect rgb(225, 239, 236)
        Note over S,O: una sola transacción
        S->>D: aprobar()
        D->>M: reservar()
        Note over D,M: la solicitud pasa a APROBADA y la mascota a RESERVADA
        S->>O: rechazar("Otra solicitud fue aprobada")
        S->>S: publica un evento por cada cambio de estado
    end
    S-->>C: detalle de la solicitud
    C-->>R: 200 OK
    S--)N: un evento por solicitud, después del commit
    N->>N: aviso de aprobada al elegido y de rechazada a los demás
```

### CU-10 · Dar de baja una mascota (dos eventos en cadena)

```mermaid
sequenceDiagram
    autonumber
    actor R as Refugio
    participant MS as MascotaService (M2)
    participant M as Mascota
    participant SS as SolicitudService (M3)
    participant N as NotificacionService (M5)

    R->>MS: DELETE /api/v1/mascotas/{id}
    MS->>M: darDeBaja()
    Note over M: pasa a NO_DISPONIBLE (regla 12)
    MS->>MS: publica MascotaDadaDeBajaEvent
    MS--)SS: alDarDeBajaMascota(evento), en la misma transacción
    SS->>SS: cancela cada solicitud activa de esa mascota
    SS->>SS: publica SolicitudEstadoCambiadoEvent por cada una
    MS-->>R: 204 No Content
    SS--)N: después del commit
    N->>N: aviso "Se canceló la solicitud…" a cada adoptante
```

Los dos eventos se escuchan en momentos distintos, a propósito:

- **La baja de la mascota** se procesa **en la misma transacción** (`@EventListener`): si cancelar
  alguna solicitud fallara, la baja también se deshace. Nunca queda una mascota dada de baja con
  solicitudes activas.
- **Los avisos** se crean **después de confirmar** (`@TransactionalEventListener(AFTER_COMMIT)`, en
  una transacción nueva): si la operación principal se deshace, no se avisa nada, y si falla el aviso,
  la operación principal no se pierde.
