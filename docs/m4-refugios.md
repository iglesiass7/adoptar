# M4 · Refugios

Perfil público de cada refugio, perfil propio para su panel y verificación por parte del
administrador. Código en `backend/src/main/java/com/adoptar/refugios`. Tabla: `refugios`.

La ficha del refugio nace en el registro (CU-02, módulo M1) con estado `PENDIENTE`. A partir de ahí,
verla y verificarla es de este módulo.

## Casos de uso

| CU | Nombre | Actor | Endpoint |
| --- | --- | --- | --- |
| CU-22 | Ver el perfil público de un refugio | Visitante | `GET /api/v1/refugios/{id}` |
| CU-23 | Panel del refugio: mis mascotas y solicitudes | Refugio | `GET /api/v1/refugios/mi-perfil`, más `GET /api/v1/mascotas?refugioId=&soloDisponibles=false` (M2) y `GET /api/v1/solicitudes/recibidas` (M3) |
| CU-24 | Verificar o rechazar un refugio | Administrador | `GET /api/v1/admin/refugios/pendientes`, `PATCH /api/v1/admin/refugios/{id}/verificar`, `PATCH /api/v1/admin/refugios/{id}/rechazar` |

```mermaid
flowchart LR
    visitante(["👤 Visitante"])
    refugio(["🏠 Refugio"])
    admin(["🛡️ Administrador"])

    subgraph M4 ["M4 · Refugios"]
        cu22(["CU-22 Ver el perfil público"])
        cu23(["CU-23 Panel del refugio"])
        cu24(["CU-24 Verificar o rechazar un refugio"])
    end

    visitante --- cu22
    refugio --- cu23
    admin --- cu24
```

El panel (CU-23) es el caso que más módulos junta: el front arma la pantalla con el perfil del
refugio (M4), sus mascotas en cualquier estado (M2) y las solicitudes que recibió (M3), con números
de resumen y accesos a cada sección.

## Diagrama de clases

```mermaid
classDiagram
    direction LR

    class EntidadAuditada {
        <<abstract>>
        Instant createdAt
        Instant updatedAt
    }

    class Refugio {
        Long usuarioId
        String razonSocial
        String cuit
        String descripcion
        String direccion
        String provincia
        String localidad
        EstadoVerificacion estadoVerificacion
        +puedePublicar() boolean
    }

    class EstadoVerificacion {
        <<enumeration>>
        PENDIENTE
        VERIFICADO
        RECHAZADO
    }

    class RefugioService {
        +obtener(usuarioId) Refugio
        +obtenerPendientes() List~Refugio~
        +verificarRefugio(usuarioId) Refugio
        +rechazarRefugio(usuarioId) Refugio
        +obtenerPorId(id) Refugio
        +obtenerMiPerfil(usuarioId) Refugio
    }

    class RefugioResponse {
        Long usuarioId
        String razonSocial
        String cuit
        String direccion
        String descripcion
        String provincia
        String localidad
        EstadoVerificacion estadoVerificacion
    }

    EntidadAuditada <|-- Refugio
    Refugio --> EstadoVerificacion
    RefugioService ..> Refugio
    RefugioResponse ..> Refugio : se arma desde
```

En el código las clases están en minúscula (`refugio`, `estadoverificacion`, `refugioService`,
`refugioResponse`); en el diagrama van con mayúscula para que se lean como clases.

Capas del módulo:

| Capa | Clases |
| --- | --- |
| Controller | `refugioController` (perfil público y propio), `adminRefugioController` (verificación) |
| Service | `refugioService` |
| Repository | `refugioRepository` |
| Dominio | `refugio`, `estadoverificacion` |

## Verificación del refugio

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE: CU-02 se registra
    PENDIENTE --> VERIFICADO: CU-24 el admin lo verifica
    PENDIENTE --> RECHAZADO: CU-24 el admin lo rechaza
    VERIFICADO --> [*]
    RECHAZADO --> [*]
```

Mientras está `PENDIENTE` o `RECHAZADO`, el refugio puede entrar, armar su cuestionario y ver su
panel, pero no publicar mascotas (regla 11). El panel del front le explica en qué estado está.

## Reglas de negocio y dónde se controlan

| Regla | Dónde |
| --- | --- |
| Regla 11: solo un refugio `VERIFICADO` publica | `refugio.puedePublicar()`, que usa `MascotaService.publicar` (M2) |
| Un refugio nuevo nace `PENDIENTE` | `FichaRefugioRepository.crearPendiente` (M1, en el registro) y el valor por defecto de la columna |
| Solo el administrador ve los pendientes y verifica o rechaza | `SecurityConfig`: `/api/v1/admin/**` solo para `ADMIN` |
| El perfil propio es solo para refugios, y es el del usuario logueado | `SecurityConfig` (`/api/v1/refugios/mi-perfil` con rol `REFUGIO`) y el id sale del token |
| El perfil público se ve sin cuenta | `SecurityConfig` (`GET /api/v1/refugios/*` público) |
| Un refugio que no existe responde 404 | `refugioService.obtener` (`RecursoNoEncontradoException`) |
| CUIT único y con formato `30-12345678-9` | Registro (M1) y `CHECK`/`UNIQUE` en la base |

Los tests: `RefugiosTests` (de punta a punta). Prueban sobre todo quién puede hacer cada cosa:
solo el admin verifica, rechaza y ve los pendientes; el perfil público se ve sin cuenta; "mi perfil"
es siempre el del refugio logueado.

## Decisiones de diseño

- **El refugio comparte el id con su usuario** (`usuario_id` es la clave). No hay un id propio ni una
  relación aparte: cada cuenta de refugio tiene exactamente una ficha.
- **La regla de publicación vive en el refugio** (`puedePublicar()`), y la consulta M2 al publicar.
  Así, si cambia la regla (por ejemplo, permitir publicar a los pendientes con un límite), cambia en
  un solo lugar.
- **El CUIT y la dirección viajan en la respuesta**: el administrador los necesita para verificar y
  el perfil público los muestra.
- **Verificar y rechazar son `PATCH`** sobre el recurso del refugio: cambian solo su estado.

## Cómo interactúa con los otros módulos

- **M1 · Usuarios:** al registrarse un refugio (CU-02), M1 crea la cuenta y la ficha mínima en estado
  `PENDIENTE`, en la misma transacción.
- **M2 · Mascotas:** `MascotaService` usa `refugioService.obtener` para la regla 11, la ubicación por
  defecto de la mascota y la razón social de la ficha.
- **M3 · Solicitudes:** `CuestionarioService` usa `refugioService.obtener` para controlar que el
  refugio exista antes de listar o crear preguntas.

## Límites conocidos

- **Verificar y rechazar no miran el estado actual:** se puede verificar un refugio rechazado o
  rechazar uno verificado. Lo prolijo sería que `refugio` tuviera métodos `verificar()` y
  `rechazar()` que validen la transición, como hace `Mascota`, en lugar de setters.
- `refugio` todavía es una entidad con setters, a diferencia del resto del dominio.
- El refugio no puede editar su perfil desde la app (razón social, descripción, dirección): solo se
  cargan en el registro. Los datos de contacto de la cuenta sí se editan en "Mi cuenta".
- Las clases están en minúscula, contra la convención de Java. Para renombrarlas en Windows hay que
  usar `git mv` (cambiar solo mayúsculas no lo detecta Git).
