# Informe de decisiones de diseño

AdoptAR conecta refugios con personas que quieren adoptar y gestiona el proceso completo, desde que
se publica una mascota hasta que se entrega. Lo que lo separa de un ABM es el núcleo: una solicitud
de adopción que nace, se revisa, se aprueba o se rechaza y puede caerse en el medio, con reglas que
afectan a otras solicitudes y a la mascota.

Este informe explica **qué decidimos y por qué**. Cada decisión sigue el mismo orden: el problema, la
solución, dónde está en el código, qué alternativas descartamos y qué consecuencias tiene. Los
diagramas de conjunto están en [modelo.md](modelo.md) y los casos de uso en
[casos-de-uso.md](casos-de-uso.md).

**Índice**

1. [Arquitectura](#1-arquitectura)
2. [Patrones de diseño](#2-patrones-de-diseño)
3. [Persistencia](#3-persistencia)
4. [Transacciones y concurrencia](#4-transacciones-y-concurrencia)
5. [Seguridad](#5-seguridad)
6. [API y manejo de errores](#6-api-y-manejo-de-errores)
7. [Frontend](#7-frontend)
8. [Calidad: tests e integración continua](#8-calidad-tests-e-integración-continua)
9. [Deploy](#9-deploy)
10. [Qué quedó afuera y límites conocidos](#10-qué-quedó-afuera-y-límites-conocidos)

---

## 1. Arquitectura

### 1.1 Monolito modular, organizado por módulos y no por capas

**Problema.** Somos cinco personas trabajando en paralelo sobre un dominio con partes muy acopladas
(aprobar una solicitud cambia la mascota y otras solicitudes).

**Decisión.** Una sola aplicación Spring Boot con un paquete por módulo del enunciado: `usuarios`,
`mascotas`, `solicitudes`, `refugios` y `notificaciones`, más `config` (seguridad, CORS, Swagger) y
`shared` (lo común a todos). Cada integrante trabaja en su carpeta.

**Alternativas descartadas.**

- *Paquetes por capa* (`controllers/`, `services/`, `repositories/`): mezcla todos los módulos en
  cada carpeta, genera conflictos al mergear y no deja ver dónde termina un módulo.
- *Microservicios*: CU-18 necesita aprobar, reservar y rechazar en una sola transacción; repartido
  en servicios sería una transacción distribuida. Además serían cinco deploys en vez de uno. El
  enunciado lo descarta explícitamente: "un monolito bien estratificado es más difícil de hacer bien
  y demuestra más".

**Consecuencias.** Las transacciones son locales y simples. Las fronteras entre módulos quedan
marcadas por los services públicos y los eventos: si algún día se separa un módulo, ya está claro
por dónde cortar.

### 1.2 Cuatro capas, con las flechas en un solo sentido

| Capa | Qué hace | Ejemplo |
| --- | --- | --- |
| Controller | Habla HTTP: recibe el DTO validado, saca el usuario del token y elige el código de respuesta | `SolicitudController` |
| Service | Orquesta el caso de uso: abre la transacción, controla quién puede hacer qué y coordina entidades y otros módulos | `SolicitudService` |
| Repository | Habla con la base, con Spring Data JPA | `SolicitudRepository` |
| Dominio | Sabe las reglas y los estados | `Solicitud`, `EstadoSolicitud` |

Cada capa conoce a la de abajo y nunca a la de arriba.

### 1.3 Modelo de dominio rico: las reglas viven en las entidades

**Problema.** El enunciado pide que "cualquier transición que no esté en el diagrama tire una
excepción de dominio. No un `if` en el controller: una excepción del modelo".

**Decisión.** Las entidades no son bolsas de getters y setters: `Solicitud` tiene `aprobar()`,
`rechazar(motivo)`, `cancelar()`, `completar()`; `Mascota` tiene `reservar()`, `marcarAdoptada()`,
`liberar()`, `darDeBaja()`. No hay setters de estado. Cada método valida la transición y lanza una
excepción de negocio si no corresponde (`TransicionSolicitudInvalidaException`,
`CambioDeEstadoInvalidoException`).

Los objetos se crean con métodos de fábrica que validan las reglas de creación:
`Solicitud.crear(mascota, adoptanteId)` falla si la mascota no está disponible (regla 1) y
`Mascota.publicar(refugioId, datos)` falla si no hay fotos (regla 13). Los constructores quedan
`protected`, solo para JPA.

**Consecuencias.** Una regla está en un solo lugar y vale para todos los caminos: la API, la tarea
programada o un evento. Se prueba con tests unitarios rápidos, sin base de datos (`SolicitudTest`,
`MascotaTest`).

La excepción es M4: `refugio` todavía tiene setters y la verificación la cambia el service (ver
[límites conocidos](#10-qué-quedó-afuera-y-límites-conocidos)).

### 1.4 Cómo se hablan los módulos

- **Por services:** un módulo usa el service público de otro, nunca su repository.
  `SolicitudService` le pide la mascota a `MascotaService.obtener` y el perfil a
  `PerfilAdoptanteService.obtener`.
- **Por id:** entre módulos, las entidades se referencian por id (`refugioId`, `adoptanteId`,
  `usuarioId`). Así un módulo no depende del mapeo JPA de otro. La única relación JPA entre módulos
  es `Solicitud → Mascota`, porque la solicitud cambia el estado de la mascota en la misma
  transacción.
- **Por eventos:** cuando el que avisa no tiene por qué conocer al que reacciona (siguiente sección).
- **Sin ciclos:** `usuarios` y `refugios` no dependen de nadie; `mascotas` usa `refugios`;
  `solicitudes` usa `mascotas`, `usuarios` y `refugios`; `notificaciones` solo escucha.

---

## 2. Patrones de diseño

| Patrón | Dónde | Para qué |
| --- | --- | --- |
| [State](#21-state-el-ciclo-de-vida-de-la-solicitud-y-de-la-mascota) | `EstadoSolicitud`, `EstadoMascota` | Que solo existan las transiciones del diagrama |
| [Observer](#22-observer-eventos-de-dominio) | `SolicitudEstadoCambiadoEvent`, `MascotaDadaDeBajaEvent` | Reaccionar a un cambio sin acoplar módulos |
| [Strategy](#23-strategy-la-compatibilidad-adoptantemascota) | `CriterioCompatibilidad` y sus tres implementaciones | Calcular la compatibilidad con criterios intercambiables |
| [Specification](#24-specification-la-búsqueda-con-filtros) | `MascotaSpecs` | Combinar filtros opcionales en la búsqueda |
| [Otros](#25-otros-patrones-que-aparecen) | Repository, DTO, Factory Method, Layer Supertype | Ver 2.5 |

### 2.1 State: el ciclo de vida de la solicitud y de la mascota

**Problema.** Una solicitud tiene 8 estados y 15 transiciones válidas. Todas las demás tienen que
fallar, vengan de donde vengan (la API, la tarea programada o un evento).

**Solución.** Cada estado sabe a qué estados puede pasar. `EstadoSolicitud` es un enum en el que cada
constante redefine `siguientes()`; los estados finales devuelven un conjunto vacío:

```java
public enum EstadoSolicitud {
    ENVIADA {
        @Override
        public Set<EstadoSolicitud> siguientes() {
            return EnumSet.of(EN_REVISION, RECHAZADA, EXPIRADA, CANCELADA);
        }
    },
    // EN_REVISION, ENTREVISTA y APROBADA, igual
    COMPLETADA, RECHAZADA, CANCELADA, EXPIRADA;

    public Set<EstadoSolicitud> siguientes() {
        return EnumSet.noneOf(EstadoSolicitud.class);   // los finales no pasan a ningún lado
    }

    public boolean puedePasarA(EstadoSolicitud destino) {
        return destino != null && siguientes().contains(destino);
    }
}
```

`Solicitud` es el **contexto**: cada método de negocio valida contra el estado actual antes de
cambiar.

```java
public void aprobar() {
    validarTransicion(EstadoSolicitud.APROBADA);   // si no se puede, TransicionSolicitudInvalidaException
    this.mascota.reservar();
    this.estado = EstadoSolicitud.APROBADA;
    this.fechaDecision = Instant.now();
}
```

`EstadoMascota` y `Mascota` siguen el mismo esquema.

**Por qué un enum y no una clase por estado.** En el State "de libro" (GoF) cada estado es una clase
que implementa todas las operaciones (`aprobar()`, `rechazar()`…) y decide qué hacer. Lo
descartamos porque:

- Lo único que cambia de un estado a otro es **a qué puede pasar**. Lo que hace aprobar (reservar la
  mascota, guardar la fecha) es igual venga de `EN_REVISION` o de `ENTREVISTA`. Con clases por estado
  ese código se repetiría o necesitaría una clase base.
- Serían 8 clases más una interfaz para lo que hoy son unas 40 líneas.
- Un enum se guarda tal cual en la base (`@Enumerated(EnumType.STRING)`) y la base lo controla con un
  `CHECK`.
- El diagrama de estados del enunciado se lee directamente en el código: cada `EnumSet.of(...)` es
  una fila del diagrama.

**Consecuencias.** Agregar un estado es agregar una constante con sus siguientes. `EstadoSolicitudTest`
recorre la matriz completa de transiciones. Si un día un estado necesitara comportamiento propio
(por ejemplo, otra acción al aprobar), se pasaría al State clásico sin cambiar la API de `Solicitud`.

### 2.2 Observer: eventos de dominio

**Problema.** Hay dos reacciones que no conviene programar como llamadas directas:

1. Cada cambio de estado de una solicitud tiene que generar un aviso (regla 15). Si `SolicitudService`
   llamara a `NotificacionService`, solicitudes dependería de notificaciones; y si fallara el aviso,
   se desharía la aprobación.
2. Dar de baja una mascota tiene que cancelar sus solicitudes activas (regla 12). Si `MascotaService`
   llamara a `SolicitudService` habría un ciclo, porque solicitudes ya depende de mascotas.

**Solución.** El módulo donde pasa algo **publica un evento** con `ApplicationEventPublisher` y no
sabe quién lo escucha. Los interesados se suscriben con un método anotado. Los eventos son `record`s
inmutables.

```mermaid
classDiagram
    direction LR
    class ApplicationEventPublisher {
        <<Spring>>
        +publishEvent(evento)
    }
    class SolicitudEstadoCambiadoEvent {
        <<record>>
        Long solicitudId
        Long adoptanteId
        Long refugioId
        String nombreMascota
        EstadoSolicitud estadoNuevo
        Long hechoPor
        String detalle
    }
    class MascotaDadaDeBajaEvent {
        <<record>>
        Long mascotaId
    }
    SolicitudService ..> ApplicationEventPublisher : publica
    MascotaService ..> ApplicationEventPublisher : publica
    ApplicationEventPublisher ..> NotificacionService : alCambiarEstadoSolicitud()
    ApplicationEventPublisher ..> SolicitudService : alDarDeBajaMascota()
    SolicitudService ..> SolicitudEstadoCambiadoEvent
    MascotaService ..> MascotaDadaDeBajaEvent
```

| Evento | Lo publica | Lo escucha | Cuándo se procesa |
| --- | --- | --- | --- |
| `MascotaDadaDeBajaEvent` | `MascotaService.darDeBaja` | `SolicitudService.alDarDeBajaMascota` (`@EventListener`) | En la misma transacción |
| `SolicitudEstadoCambiadoEvent` | `SolicitudService` y `ExpiracionSolicitudesService` | `NotificacionService.alCambiarEstadoSolicitud` | Después del commit, en una transacción nueva |

**El momento importa.**

- La baja de la mascota se escucha **en la misma transacción**: si cancelar alguna solicitud falla,
  la baja también se deshace. Nunca queda una mascota dada de baja con solicitudes activas.
- Los avisos se crean **después de confirmar**
  (`@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Transactional(propagation = REQUIRES_NEW)`).
  Si la aprobación se deshace, no se avisa nada (`NotificacionesTests.siLaTransaccionQuePublicoElEventoSeDeshaceNoSeAvisaNada`).
  Si el aviso falla, la aprobación no se pierde.

**A quién se avisa.** El evento dice quién hizo el cambio (`hechoPor`). Si lo hizo el adoptante (por
ejemplo, cancelar), se le avisa al refugio; si no, al adoptante. El texto sale de
`TipoNotificacion.segun(estadoNuevo)`.

**Alternativas descartadas.** Llamadas directas (acoplamiento y ciclo, explicado arriba). Un broker
de mensajes (RabbitMQ, Kafka): agrega infraestructura sin necesidad en un monolito.

**Consecuencias.** Agregar avisos por mail sería un listener más, sin tocar M3. El costo: los eventos
viven en memoria. Si la aplicación se cayera justo entre el commit y la creación del aviso, ese
aviso se perdería. La solución robusta sería el patrón *Transactional Outbox*; para este sistema no
lo justificamos.

### 2.3 Strategy: la compatibilidad adoptante–mascota

**Problema.** El enunciado pide "un algoritmo de matching simple y explicable". Tiene que combinar
varios criterios, mostrar por qué da lo que da y ser fácil de extender.

**Solución.** Cada criterio es una estrategia que implementa la misma interfaz; el evaluador recibe
todas las que haya y suma.

```mermaid
classDiagram
    direction LR
    class CriterioCompatibilidad {
        <<interface>>
        +evaluar(adoptante, mascota) ResultadoCriterio
    }
    class CriterioEspacioPorTamanio {
        máximo 40
    }
    class CriterioUbicacion {
        máximo 30
    }
    class CriterioConvivencia {
        máximo 30
    }
    class EvaluadorCompatibilidad {
        -List~CriterioCompatibilidad~ criterios
        +evaluar(adoptante, mascota) EvaluacionCompatibilidad
    }
    class ResultadoCriterio {
        <<record>>
        String nombre
        int puntaje
        int maximo
        String observacion
    }
    CriterioCompatibilidad <|.. CriterioEspacioPorTamanio
    CriterioCompatibilidad <|.. CriterioUbicacion
    CriterioCompatibilidad <|.. CriterioConvivencia
    EvaluadorCompatibilidad o-- "*" CriterioCompatibilidad
    CriterioCompatibilidad ..> ResultadoCriterio
```

| Criterio | Qué mira | Puntaje |
| --- | --- | --- |
| Espacio y tamaño | Vivienda y patio del adoptante contra el tamaño de la mascota | De 10 a 40 (por ejemplo, grande en casa con patio: 40; grande sin patio: 10) |
| Ubicación | Provincia y localidad de los dos | 30 misma localidad, 20 misma provincia, 5 otra provincia |
| Convivencia | Si el adoptante ya tiene otras mascotas | 30 si no tiene, 15 si tiene (conviene evaluar la adaptación) |

```java
public EvaluacionCompatibilidad evaluar(PerfilAdoptanteResponse adoptante, Mascota mascota) {
    List<ResultadoCriterio> resultados = criterios.stream()
            .map(criterio -> criterio.evaluar(adoptante, mascota))
            .toList();
    int puntajeTotal = resultados.stream().mapToInt(ResultadoCriterio::puntaje).sum();
    int puntajeMaximo = resultados.stream().mapToInt(ResultadoCriterio::maximo).sum();
    // ... porcentaje sobre 100
}
```

Spring inyecta en el constructor la lista de todas las clases `@Component` que implementan la
interfaz. **Agregar un criterio es agregar una clase**: no se toca el evaluador ni los otros criterios
(principio abierto/cerrado). Cada resultado trae su observación, así el refugio ve por qué dio ese
puntaje (en el front: la tarjeta "Compatibilidad" del detalle).

Es un Strategy donde se aplican todas las estrategias y se suman, en lugar de elegir una. La
alternativa era un método largo con `if` anidados en el service: imposible de probar por separado
(`CompatibilidadTest` prueba cada criterio aislado).

### 2.4 Specification: la búsqueda con filtros

**Problema.** El catálogo (CU-07) tiene siete filtros opcionales: especie, tamaño, sexo, provincia,
edad máxima, refugio y "solo disponibles". Combinados dan más de cien variantes. Con métodos derivados
de Spring Data (`findByEspecieAndTamanioAnd…`) serían decenas de métodos; armando el JPQL con strings,
es frágil y fácil de romper.

**Solución.** Cada filtro es una `Specification<Mascota>` y se combinan con `and()` solo los que vienen
en el pedido:

```java
public static Specification<Mascota> segun(FiltroMascotas filtro) {
    Specification<Mascota> busqueda = todas();
    if (filtro.soloDisponibles()) {
        busqueda = busqueda.and(enEstado(EstadoMascota.DISPONIBLE));
    }
    if (filtro.especie() != null) {
        busqueda = busqueda.and(deEspecie(filtro.especie()));
    }
    // tamaño, sexo, provincia, edad máxima y refugio, igual
    return busqueda;
}
```

`MascotaRepository` extiende `JpaSpecificationExecutor`, así que la búsqueda es una sola llamada con
paginación y orden (las más nuevas primero). La edad se filtra por fecha de nacimiento: "hasta 3
años" es haber nacido después de hace 4 años.

**Consecuencias.** Un filtro nuevo es un método nuevo en `MascotaSpecs` y un `if`. Cada
especificación se puede probar sola. El índice `ix_mascotas_busqueda (estado, especie, provincia)`
acompaña los filtros más usados.

### 2.5 Otros patrones que aparecen

- **Repository:** el acceso a datos está detrás de interfaces de Spring Data JPA
  (`SolicitudRepository`, `MascotaRepository`…). Los services no escriben SQL.
- **DTO:** la API nunca expone entidades. Entra un `record` validado con Bean Validation
  (`CrearSolicitudRequest`) y sale otro armado con un método `de(...)`
  (`SolicitudDetalleResponse.de(...)`). El enunciado sugería MapStruct; con `record`s y un método de
  conversión por DTO alcanzó, sin generación de código.
- **Factory Method:** `Solicitud.crear`, `Mascota.publicar`, `Pregunta.crear`, `Entrevista.agendar`,
  `Adopcion.registrar`, `Notificacion.crear`, `Usuario.nuevoAdoptante`. Las reglas de creación quedan
  en un solo lugar.
- **Layer Supertype:** `EntidadAuditada` (`@MappedSuperclass`) le da a todas las entidades
  `createdAt` y `updatedAt`, que completa la auditoría de Spring Data (`@EnableJpaAuditing`).
- **Inyección de dependencias por constructor:** todas las dependencias son `final` y se reciben en el
  constructor; los tests pueden armar los objetos sin Spring.

---

## 3. Persistencia

- **PostgreSQL, una base relacional.** El dominio es relacional puro (refugio ↔ mascota ↔ solicitud ↔
  adoptante) y necesita transacciones e integridad referencial. MongoDB quedó descartado en el
  enunciado por esa razón.
- **El esquema versionado con Flyway.** `V1__esquema_inicial.sql` crea las 11 tablas. Una migración
  que ya se aplicó no se edita nunca: un cambio es una migración nueva (`V2__...`). Los datos de
  prueba son una migración *repetible* (`R__datos_demo.sql`) que se vuelve a cargar cuando cambia el
  archivo. Hibernate no toca el esquema (`ddl-auto: validate`).
- **Las reglas también en la base.** Además del código, la base las asegura con índices únicos
  parciales (`uq_solicitud_activa_por_mascota` para la regla 2, `uq_una_aprobada_por_mascota` para la
  7), `CHECK`s (rechazo con motivo, formato de CUIT, valores de cada enum) y `NOT NULL` (salud,
  regla 13). Si un error en el código dejara pasar algo, la base lo frena.
- **Bajas lógicas.** Nada importante se borra: la mascota pasa a `NO_DISPONIBLE`, la pregunta a
  `activa = false` y la cuenta a `activo = false`. Las solicitudes viejas conservan sus respuestas y
  el historial queda completo.
- **Enums como texto** (`@Enumerated(EnumType.STRING)`): la base se lee sin tablas de códigos y
  agregar un valor al final no corre los demás.
- **Fotos como URL:** se guarda el link, nunca la imagen. Subir archivos necesita un almacenamiento
  aparte y quedó fuera de alcance.
- **Índices** para las consultas frecuentes: búsqueda del catálogo, mascotas de un refugio,
  solicitudes por mascota y estado, solicitudes por adoptante y estado (regla 3).

## 4. Transacciones y concurrencia

- **Cada caso de uso es una transacción**, abierta en el service con `@Transactional`; las consultas
  usan `readOnly = true`.
- **CU-18 es atómico:** aprobar la solicitud, reservar la mascota y rechazar las competidoras pasa
  todo junto o no pasa nada. Es el lugar del proyecto donde se ve la atomicidad (diagrama en
  [modelo.md](modelo.md#cu-18--aprobar-una-solicitud)).
- **Dos refugios no pueden aprobar dos solicitudes de la misma mascota al mismo tiempo:** aunque las
  dos transacciones lleguen juntas, el índice parcial `uq_una_aprobada_por_mascota` hace fallar a la
  segunda.
- **Los avisos, después del commit** (sección 2.2): nunca se avisa algo que se deshizo.
- **La expiración (CU-21) es una tarea programada:** `@Scheduled(cron = "0 0 3 * * *")` corre todos
  los días a las 3 y pasa a `EXPIRADA` solo las `ENVIADA` de hace más de 30 días.

## 5. Seguridad

- **Token JWT, sin sesiones en el servidor.** Al iniciar sesión, la API devuelve un token firmado con
  HS256 que lleva el id del usuario (`sub`), su rol y su mail, y vence a las 8 horas. Cada pedido lo
  manda en `Authorization: Bearer`. El servidor no guarda estado y encaja con un frontend separado.
  La clave de firma es una variable de entorno (`JWT_SECRETO`), nunca está en el repo.
- **Una cuenta desactivada pierde el acceso en el acto:** además de la firma y el vencimiento, el
  validador del token controla que la cuenta siga activa.
- **Dos niveles de permisos.** Las reglas por ruta y rol están juntas en `SecurityConfig` (por
  ejemplo, `/api/v1/admin/**` solo para `ADMIN`; `GET /api/v1/mascotas/**` público). Las reglas de
  propiedad ("solo el refugio dueño") van en cada service y responden 403.
- **El usuario sale del token, nunca del pedido:** los controllers toman el id de
  `@AuthenticationPrincipal Jwt`. Un pedido no puede actuar en nombre de otro
  (`NotificacionesTests.elUsuarioSaleDelTokenYNoDeUnEncabezado`).
- **Contraseñas con BCrypt**, nunca en texto plano. Cambiar la contraseña pide la actual.
- **CORS solo para el front:** los orígenes permitidos salen de `CORS_ORIGENES`.
- **El front oculta lo que no corresponde, pero no protege:** las pantallas por rol son comodidad; la
  seguridad real está en el backend, que controla cada pedido.

## 6. API y manejo de errores

- **REST con recursos en plural** (`/api/v1/mascotas`, `/api/v1/solicitudes`) y el verbo según la
  operación: `GET` consulta, `POST` crea, `PUT` reemplaza, `DELETE` da de baja.
- **Cada transición de estado es su propio endpoint** (`POST /solicitudes/{id}/aprobar`, `/rechazar`,
  `/entregar`…) en lugar de un `PATCH` genérico del estado. Cada transición tiene datos propios
  (el motivo del rechazo, la fecha de entrega), permisos propios y efectos propios (aprobar reserva la
  mascota). Así la API dice qué se puede hacer, Swagger lo documenta y no se puede "saltar" un estado.
- **Códigos de respuesta claros:** 201 al crear, 200 o 204 si sale bien, 400 si un dato está mal
  (con el detalle de cada campo), 401 sin sesión, 403 sin permiso, 404 si no existe y 409 si se
  viola una regla de negocio.
- **Todos los errores con el mismo formato**, `ProblemDetail` (RFC 9457), incluidos los 401 y 403 que
  corta Spring Security. Las excepciones de negocio heredan de `ReglaDeNegocioException` y
  `GlobalExceptionHandler` las traduce a 409 con su mensaje. Los errores de validación traen
  `errores: [{campo, mensaje}]` y el front muestra cada mensaje al lado de su campo.
- **Listados paginados** con el mismo formato (`Pagina<T>`: contenido, página, tamaño y totales).
- **Documentación viva** con springdoc-openapi: Swagger UI en `/swagger-ui.html`.

## 7. Frontend

Detalle en [frontend.md](frontend.md). Lo central:

- **React + TypeScript + Vite**, sin librerías de estado: `useState` y dos hooks propios
  (`useCarga` para traer datos y `useEnvio` para formularios), como recomendaba el enunciado.
- **Un único cliente HTTP** (`api/cliente.ts`): agrega el token, traduce los `ProblemDetail` a un
  error con mensaje y errores por campo, cierra la sesión si el token venció y avisa si el servidor
  tarda (el plan gratis de Render duerme el backend).
- **Una función por endpoint** (`api/servicios.ts`) y los tipos de la API en `api/tipos.ts`, con los
  mismos nombres que los DTO del backend.
- **Rutas por rol** con react-router: `<Protegida roles={['REFUGIO']}>` manda a ingresar si no hay
  sesión y avisa si el rol no corresponde.
- **Responsive y con modo oscuro**, con las acciones peligrosas (rechazar, dar de baja) confirmadas
  en el mismo lugar, sin ventanas emergentes.

## 8. Calidad: tests e integración continua

- **Tests unitarios del dominio**, sin Spring ni base: `SolicitudTest`, `EstadoSolicitudTest`,
  `MascotaTest`, `CompatibilidadTest`, `NotificacionTest`. Corren en milisegundos.
- **Tests de punta a punta** con MockMvc y un **PostgreSQL real** levantado por Testcontainers: cada
  test hace el pedido HTTP, pasa por seguridad, service y base, y controla la respuesta y el estado
  final. Así se prueban también los índices parciales y los `CHECK`.
- **El test más valioso** es el de CU-18:
  `FlujoSolicitudTests.aprobarUnaSolicitudReservaLaMascotaYRechazaCompetidoras`.
- **Integración continua** con GitHub Actions en cada push y pull request: el backend corre
  `mvnw verify` y el front, lint y build. En `main`, un PR no se puede mergear con la CI en rojo, y
  Render no publica un commit de `dev` que no pasó la CI.

## 9. Deploy

- **Render** (backend en Docker y front como sitio estático) **+ Neon** (PostgreSQL), en planes
  gratis. El paso a paso está en [deploy.md](deploy.md).
- **Configuración por variables de entorno:** URL y contraseña de la base, clave del JWT y orígenes de
  CORS. Ningún secreto está en el repo.
- **Perfil `prod`** con el pool de conexiones chico, para no agotar el plan gratis y dejar que Neon
  duerma la base.
- **Publicación automática:** cada merge a `dev` con la CI en verde se publica solo.

## 10. Qué quedó afuera y límites conocidos

**Fuera de alcance a propósito** (la lista del enunciado): chat en tiempo real, pagos, app nativa,
mapas, notificaciones push, recomendaciones con machine learning, historia clínica completa y carga
masiva.

**Opcionales que no se hicieron:** CU-05 recuperar contraseña, CU-11 favoritas, CU-27 denunciar una
publicación y CU-28 dashboard de métricas.

**Límites conocidos y qué haríamos:**

| Límite | Qué haríamos |
| --- | --- |
| Las fotos se cargan como links, no como archivos | Subida a un almacenamiento de objetos (S3 o similar) |
| Los avisos quedan en la base, no se mandan por mail | Un listener más que mande el mail (sección 2.2) |
| Los eventos viven en memoria: si la app se cae entre el commit y el aviso, el aviso se pierde | Transactional Outbox |
| Verificar o rechazar un refugio no mira el estado actual (se puede verificar uno rechazado) | Darle a `refugio` métodos `verificar()` y `rechazar()` que validen el estado, como `Mascota` |
| El listado de notificaciones no está paginado | Paginarlo como el resto |
| Cambiar la contraseña no invalida los tokens ya emitidos (siguen hasta vencer, 8 h) | Guardar una "versión de credenciales" en el token |
| `Pagina` está en `usuarios.dto` y la usan otros módulos | Moverla a `shared` |
| Las clases de M4 están en minúscula (`refugio`, `refugioService`) | Renombrarlas con `git mv` para respetar la convención de Java |
