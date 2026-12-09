# Deploy: Render + Neon

AdoptAR se publica gratis: el backend y el front en [Render](https://render.com), la base de datos en [Neon](https://neon.com). Cada merge a `dev` con la CI en verde se publica solo.

```mermaid
flowchart LR
    U([Navegador]) -->|1. baja la página| F["Front React<br/>Render · sitio estático"]
    U -->|2. pedidos a /api con el token| A["API Spring Boot<br/>Render · Docker"]
    A -->|SQL| B[("PostgreSQL<br/>Neon")]
```

La configuración de los dos servicios está en [`render.yaml`](../render.yaml). La base no está ahí porque la gratis de Render se borra a los 30 días.

## Qué se usa y qué límites importan

| Pieza | Dónde | Plan gratis | Lo que hay que saber |
| --- | --- | --- | --- |
| Front | Render, sitio estático | Siempre prendido | Responde al instante |
| API | Render, web service (Docker) | 512 MB de RAM, 0,1 CPU, 750 h/mes | Se duerme a los 15 min sin pedidos y el primero tarda alrededor de un minuto en despertarla |
| Base | Neon | 1 GB por proyecto, 100 horas de cómputo por mes | Se duerme a los 5 min sin uso y se despierta sola; no vence |

Fuentes: [Render, plan gratis](https://render.com/docs/free), [Render, precios](https://render.com/pricing), [Neon, límites del plan gratis](https://neon.com/docs/introduction/limits). Datos de diciembre de 2026: los planes gratis cambian seguido.

## Paso 1: crear la base en Neon

1. Entrá a [neon.com](https://neon.com) y creá la cuenta con GitHub.
2. Creá un proyecto:
    - Nombre: `adoptar`.
    - Versión de Postgres: 17 (la misma que en `docker-compose.yml`).
    - Región: **AWS US East 1 (N. Virginia)**, la misma zona donde corre la API en Render.
3. Tocá **Connect** y **desactivá "Connection pooling"**: hace falta la conexión directa, porque Flyway se lleva mal con el pooler. El host directo no tiene `-pooler` en el nombre.
4. Anotá el host, la base, el usuario y la contraseña, y armá la URL así:

```text
jdbc:postgresql://<host>/<base>?sslmode=require
```

Por ejemplo: `jdbc:postgresql://ep-algo-123456.us-east-1.aws.neon.tech/neondb?sslmode=require`

## Paso 2: crear los servicios en Render

1. Entrá a [render.com](https://render.com), creá la cuenta con GitHub y dale acceso al repo `adoptar`.
2. **New → Blueprint** y elegí el repo. Render lee `render.yaml` y muestra los dos servicios: `adoptar-api` y `adoptar`.
3. Completá las variables que pide:

| Variable | Servicio | Valor |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | adoptar-api | La URL del paso 1 |
| `SPRING_DATASOURCE_USERNAME` | adoptar-api | El usuario de Neon |
| `SPRING_DATASOURCE_PASSWORD` | adoptar-api | La contraseña de Neon |
| `CORS_ORIGENES` | adoptar-api | `https://adoptar.onrender.com` |
| `VITE_API_URL` | adoptar | `https://adoptar-api.onrender.com` |

4. Tocá **Apply**. La primera vez el backend tarda varios minutos: compila con Maven, crea las tablas con Flyway y carga los datos de prueba.

`JWT_SECRETO` no hay que completarlo: Render genera una clave al azar.

## Paso 3: comprobar que anda

1. `https://adoptar-api.onrender.com/actuator/health` tiene que responder `{"status":"UP", ...}`.
2. `https://adoptar.onrender.com` tiene que mostrar el catálogo con las mascotas de prueba. El estado de la API y de la base está en **Estado del sistema**, al pie de la página.
3. La documentación de la API queda en `https://adoptar-api.onrender.com/swagger-ui.html`.

Nuestra demo quedó en `https://adoptar-vsw8.onrender.com` (front) y `https://adoptar-api-z7z3.onrender.com` (API).

## Si Render les puso otro nombre

Si `adoptar` o `adoptar-api` ya estaban tomados, Render agrega un sufijo (por ejemplo `adoptar-api-x1y2.onrender.com`). Mirá las URLs reales en el dashboard y corregí:

- En **adoptar-api → Environment**: `CORS_ORIGENES` con la URL real del front, con `https://` y sin barra al final.
- En **adoptar → Environment**: `VITE_API_URL` con la URL real del backend. Después hacé **Manual Deploy**, porque esa URL queda grabada en el build del front.

## Cómo se publica de ahora en más

1. Se mergea un PR a `dev`.
2. GitHub corre la CI (tests del backend y build del front).
3. Si pasa, Render vuelve a publicar los servicios. Si falla, no publica nada y queda andando la versión anterior.

## Datos de prueba y cuentas de demo

La variable `SPRING_FLYWAY_LOCATIONS` hace que se carguen los datos de `db/demo`. Todas las cuentas tienen la contraseña `adoptar123`:

| Cuenta | Rol |
| --- | --- |
| `admin@adoptar.test` | Administrador |
| `refugio.sur@adoptar.test` | Refugio verificado |
| `huellas.cba@adoptar.test` | Refugio verificado (Córdoba) |
| `patitas.oeste@adoptar.test` | Refugio pendiente de verificación |
| `ana@adoptar.test` | Adoptante con perfil completo |
| `bruno@adoptar.test` | Adoptante sin perfil |

Dos cuidados:

- **El repo es público**, así que cualquiera puede entrar con esas cuentas. Para la defensa no importa. Si lo van a mostrar afuera (por ejemplo en el CV), cambiá la contraseña del admin desde Swagger con `PUT /api/v1/usuarios/yo/password`.
- **Si alguien modifica `R__datos_demo.sql`, en el próximo deploy se borra todo**: Flyway lo vuelve a correr y el archivo empieza con un `TRUNCATE` de todas las tablas.

## Antes de mostrarlo

- La API se duerme a los 15 minutos sin uso. Abrí la página dos o tres minutos antes para despertarla.
- La tarea que vence las solicitudes viejas corre a las 3 de la mañana, pero solo si la API está despierta.

## Si algo falla

| Síntoma | Qué revisar |
| --- | --- |
| La API no arranca | Render → adoptar-api → **Logs** |
| Error de conexión a la base | Que la URL termine en `?sslmode=require` y que sea la conexión directa (sin `-pooler`) |
| `/actuator/health` anda pero el front no carga las mascotas | `CORS_ORIGENES`: tiene que ser la URL exacta del front, con `https://` y sin barra final |
| Falla el build del front | Que el servicio `adoptar` tenga `NODE_VERSION=22` |
