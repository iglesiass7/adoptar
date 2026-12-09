# AdoptAR

Plataforma de gestión de adopción de mascotas: conecta refugios con personas que quieren adoptar
y gestiona el proceso completo, desde la publicación de una mascota hasta la entrega.

Proyecto de **Diseño de Sistemas — UTN FRBA**.

![CI](https://github.com/iglesiass7/adoptar/actions/workflows/ci.yml/badge.svg)

## Demo online

| Qué | URL |
| --- | --- |
| La app | https://adoptar-vsw8.onrender.com |
| Documentación de la API (Swagger) | https://adoptar-api-z7z3.onrender.com/swagger-ui.html |

Para probarla, en **Ingresar** hay botones para entrar con las cuentas de prueba (adoptante, refugio
y administración). El plan gratis de Render apaga el backend si nadie lo usa durante 15 minutos:
la primera visita puede tardar alrededor de un minuto (la app avisa mientras tanto).

## Stack

| Capa | Tecnología |
| --- | --- |
| Backend | Java 21 · Spring Boot 4.1 · Spring Data JPA · Spring Security |
| Base de datos | PostgreSQL 17 · Flyway (migraciones versionadas) |
| Frontend | React 19 · Vite · TypeScript |
| Documentación de la API | springdoc-openapi (Swagger UI) |
| Tests | JUnit 5 · Testcontainers |
| Infraestructura | Docker Compose · GitHub Actions |

## Estructura del repositorio

```
adoptar/
├── backend/                  API REST (Spring Boot)
│   └── src/main/
│       ├── java/com/adoptar/
│       │   ├── config/           seguridad, Swagger, auditoría JPA
│       │   ├── shared/           clase base de entidades y manejo de errores
│       │   ├── usuarios/         M1 · registro, login, roles
│       │   ├── mascotas/         M2 · catálogo y búsqueda
│       │   ├── solicitudes/      M3 · el núcleo: estados y reglas de negocio
│       │   ├── refugios/         M4 · perfil y verificación
│       │   └── notificaciones/   M5 · avisos de cambios de estado
│       └── resources/
│           ├── application.yml
│           └── db/
│               ├── migration/    esquema de la base (Flyway)
│               └── demo/         datos de prueba (desarrollo y demo)
├── frontend/                 interfaz web (React + Vite)
│   └── src/
│       ├── api/                  cliente HTTP, tipos y una función por endpoint
│       ├── sesion/               sesión del usuario (token JWT)
│       ├── componentes/          piezas comunes: encabezado, formularios, tarjetas
│       ├── paginas/              una pantalla por caso de uso (adoptante/, refugio/, admin/)
│       └── util/                 formatos de fecha y hooks para pedir datos
├── docs/                     casos de uso, modelo, informe de diseño y un documento por módulo
├── docker-compose.yml        base de datos para desarrollo
└── .env.example              configuración local (copiar como .env)
```

Los paquetes se organizan **por módulo**, no por capa: así cada integrante trabaja en su carpeta
y hay menos conflictos al mergear. Dentro de cada módulo se respetan las capas
**Controller → Service → Repository → Dominio**.

## Qué hay que tener instalado

- **JDK 21**
- **Docker Desktop** (para la base de datos y para los tests)
- **Node.js 22** o superior
- **IntelliJ IDEA** (recomendado)

Maven no hace falta: el proyecto trae el *wrapper* (`mvnw`), que lo descarga solo la primera vez.

## Cómo levantarlo

**1. La base de datos** (desde la raíz del repo, con Docker Desktop abierto)

```bash
cp .env.example .env          # en CMD de Windows: copy .env.example .env
docker compose up -d
```

**2. El backend**

```bash
cd backend
./mvnw spring-boot:run        # en PowerShell o CMD: .\mvnw.cmd spring-boot:run
```

O desde IntelliJ: abrir `AdoptarApplication` y darle Run. Al arrancar, Flyway crea las tablas solo.

**3. El frontend** (en otra terminal)

```bash
cd frontend
npm install                   # solo la primera vez
npm run dev
```

| Qué | URL |
| --- | --- |
| Frontend | http://localhost:5173 |
| Estado de la API | http://localhost:8080/actuator/health |
| Documentación de la API (Swagger) | http://localhost:8080/swagger-ui.html |

Si en el frontend aparece el catálogo con las mascotas de prueba, está todo funcionando. El estado
de la API y de la base se ve en **Estado del sistema**, al pie de la página.

## Datos de prueba

Al correr en tu compu (perfil `dev`) se cargan datos de ejemplo. Todos los usuarios tienen la
contraseña `adoptar123`.

| Usuario | Para qué sirve |
| --- | --- |
| `admin@adoptar.test` | Administrador |
| `refugio.sur@adoptar.test` | Refugio verificado, con 6 mascotas y su cuestionario |
| `huellas.cba@adoptar.test` | Refugio verificado en Córdoba, con 4 mascotas y sin cuestionario |
| `patitas.oeste@adoptar.test` | Refugio pendiente de verificación (no puede publicar) |
| `ana@adoptar.test` | Adoptante con perfil completo y una solicitud enviada por Lola |
| `bruno@adoptar.test` | Adoptante sin perfil completo (todavía no puede solicitar) |

En producción (perfil `prod`) no se cargan, salvo que se pida con la variable
`SPRING_FLYWAY_LOCATIONS`, como en el deploy de la demo. Las mascotas, las fotos y cómo reiniciar los
datos están en [docs/datos-de-prueba.md](docs/datos-de-prueba.md).

## Documentación

Todo está en [docs/](docs/README.md). Para entender el diseño, en este orden:

1. [Casos de uso](docs/casos-de-uso.md): los 28 del enunciado, las 15 reglas y los tres casos detallados.
2. [Modelo del sistema](docs/modelo.md): módulos, clases, estados, base de datos y secuencias.
3. [Informe de decisiones de diseño](docs/decisiones-de-diseno.md): arquitectura, patrones y por qué.

## Deploy

La app se publica gratis en Render (backend y front) con la base en Neon. Cada merge a `dev`
con la CI en verde se publica solo. Paso a paso y cuentas de demo: [docs/deploy.md](docs/deploy.md).

## Tests

```bash
cd backend
./mvnw verify                 # en PowerShell o CMD: .\mvnw.cmd verify
```

Los tests levantan un PostgreSQL real con Testcontainers: **Docker Desktop tiene que estar abierto**.

## Cómo trabajamos

- `main` está protegida: todo entra por pull request, con 1 aprobación y la CI en verde.
- Una rama corta por tarea: `feat/solicitud-aprobar`, `fix/filtro-provincia`, `docs/readme`.
- Commits con formato: `feat(solicitudes): aprobar solicitud y rechazar competidoras`.
- Cualquier cambio en las tablas es una **migración Flyway nueva** en
  `backend/src/main/resources/db/migration` (`V2__...`, `V3__...`).
  Una migración que ya está en `main` no se edita nunca.

## Problemas comunes

| Síntoma | Solución |
| --- | --- |
| `docker compose up` falla porque el puerto 5432 está ocupado | Ya tenés un PostgreSQL instalado. Cambiá `DB_PORT` en `.env` (por ejemplo a `5433`) y volvé a levantar |
| El backend no arranca: `Connection refused` | La base no está levantada: `docker compose up -d` |
| `invalid value for parameter "TimeZone": "America/Buenos_Aires"` | Estás en una versión vieja de `main`: hacé `git pull`. La zona horaria se fija en `AdoptarApplication` y en el `pom.xml` |
| Los tests fallan con `Could not find a valid Docker environment` | Abrí Docker Desktop |
| `./mvnw: Permission denied` (Mac / Linux) | `chmod +x backend/mvnw` |

## Equipo

| Integrante | GitHub | Módulo |
| --- | --- | --- |
| Mateo Iglesias | [@iglesiass7](https://github.com/iglesiass7) | |
| | | |
| | | |
| | | |
