# Frontend

Una aplicación de una sola página (SPA) en **React 19 + TypeScript + Vite**, con **react-router**
para las pantallas. Se publica como sitio estático y habla con la API REST. Código en `frontend/src`.

## Cómo está organizado

```
frontend/src/
├── main.tsx            arranque: router + sesión + App
├── App.tsx             el mapa de pantallas (rutas) y quién puede entrar a cada una
├── index.css           todos los estilos: variables de color, modo oscuro, celular
├── api/
│   ├── cliente.ts      pedir(): el único lugar que hace fetch
│   ├── servicios.ts    una función por endpoint, agrupadas por módulo
│   ├── tipos.ts        los tipos de la API (mismos nombres que los DTO) y los textos de cada enum
│   └── salud.ts        estado de la API y la base (/actuator/health)
├── sesion/             quién inició sesión y con qué token
├── componentes/        piezas comunes: encabezado, formularios, tarjetas, avisos, paginación
├── paginas/            una pantalla por caso de uso; las de cada rol en adoptante/, refugio/ y admin/
└── util/               formatos de fecha, hooks para pedir datos y leer la URL
```

## Pantallas

| Ruta | Pantalla | Quién | Casos de uso |
| --- | --- | --- | --- |
| `/` | Catálogo con filtros | Todos | CU-07 |
| `/mascotas/:id` | Ficha de la mascota | Todos | CU-08 |
| `/refugios/:id` | Perfil público del refugio | Todos | CU-22 |
| `/ingresar` | Ingresar (con botones de cuentas de prueba) | Todos | CU-03 |
| `/registro` | Crear cuenta de adoptante o de refugio | Todos | CU-01, CU-02 |
| `/estado` | Estado de la API y la base (enlace al pie) | Todos | — |
| `/perfil` | Mi perfil de adoptante | Adoptante | CU-04 |
| `/mascotas/:id/solicitar` | Cuestionario y envío de la solicitud | Adoptante | CU-13 |
| `/mis-solicitudes` | Mis solicitudes, con filtro por estado | Adoptante | CU-14 |
| `/panel` | Panel: verificación, números y mis mascotas (editar, dar de baja) | Refugio | CU-23, CU-10 |
| `/panel/mascotas/nueva` | Publicar una mascota | Refugio | CU-06 |
| `/panel/mascotas/:id/editar` | Editar una mascota | Refugio | CU-09 |
| `/panel/cuestionario` | Preguntas del cuestionario | Refugio | CU-12 |
| `/panel/solicitudes` | Solicitudes recibidas, con filtro por estado y mascota | Refugio | CU-23 |
| `/solicitudes/:id` | Detalle de la solicitud con las acciones que correspondan | Adoptante y Refugio | CU-14 a CU-20 |
| `/admin/refugios` | Refugios pendientes de verificación | Administrador | CU-24 |
| `/admin/usuarios` | Cuentas: desactivar y reactivar | Administrador | Extra |
| `/notificaciones` | Bandeja de notificaciones | Cualquier usuario | CU-26 |
| `/cuenta` | Mis datos y cambio de contraseña | Cualquier usuario | Extra |

El **detalle de la solicitud** cambia según quién lo mira y el estado: el adoptante ve el avance, la
compatibilidad y un botón para cancelar; el refugio ve además los datos de contacto y el próximo
paso (tomar en revisión, agendar entrevista, registrar el resultado, aprobar, rechazar con motivo,
registrar la entrega o cancelar una adopción aprobada).

## Cómo habla con la API

Todas las llamadas pasan por `pedir()` (`api/cliente.ts`), que:

- arma la URL: en desarrollo es relativa (Vite redirige `/api` al backend, ver `vite.config.ts`) y en
  producción usa `VITE_API_URL`;
- agrega el token (`Authorization: Bearer …`) y `Accept-Language: es-AR`, así los mensajes de
  validación del backend salen en castellano;
- traduce los errores `ProblemDetail` a un `ErrorApi` con el mensaje para mostrar y los errores por
  campo (`errores`), que los formularios muestran al lado de cada input;
- si la API responde 401 a un pedido con token, la sesión venció: se cierra y se pide ingresar de
  nuevo, volviendo después a la misma pantalla;
- si un pedido tarda más de 3 segundos, muestra el aviso "El servidor se está despertando": el plan
  gratis de Render apaga el backend si nadie lo usa y la primera visita tarda alrededor de un minuto.

Las pantallas no llaman a `pedir()` directamente: usan las funciones de `api/servicios.ts`
(`mascotas.buscar(filtro)`, `solicitudes.aprobar(id)`…), una por endpoint.

## La sesión

- Al ingresar, el token, su vencimiento y los datos del usuario se guardan en `localStorage`
  (`adoptar.sesion`), así la sesión sobrevive a una recarga. Un token vencido se descarta al abrir.
- `useSesion()` da el usuario, su rol y las funciones `ingresar` y `salir`.
- **Salir recarga la aplicación** desde cero: no queda en memoria nada del usuario anterior.
- `<Protegida roles={[...]}>` envuelve las pantallas que necesitan sesión: sin sesión manda a
  "Ingresar" (con `?desde=` para volver después) y con otro rol muestra un aviso. Es solo navegación:
  **la seguridad real la controla el backend en cada pedido**.

## Datos y formularios

- `useCarga(cargar, dependencias)` trae datos al abrir la pantalla y cada vez que cambian sus
  parámetros. Si llega la respuesta de una consulta vieja (el usuario cambió de filtro mientras tanto),
  la descarta. Expone `datos`, `error`, `cargando`, `recargar()` y `cambiarDatos()` para actualizar la
  pantalla con lo que devolvió una acción sin volver a pedir todo.
- `useEnvio()` maneja el envío de formularios y acciones: `enviando`, `error` y `errores` por campo.
- Los **filtros viven en la URL** (`/?especie=GATO&provincia=Córdoba`): se pueden compartir y el botón
  Atrás funciona.
- Las acciones que no tienen vuelta atrás (rechazar, dar de baja, cancelar) piden **confirmación en el
  mismo lugar**, sin ventanas emergentes del navegador.

## Estilos

CSS propio en `index.css`, sin librerías de componentes: el enunciado pedía un front simple que
funcione. Los colores son variables (`--acento`, `--superficie`…) y el **modo oscuro** solo cambia
sus valores. Todo se adapta al **celular** (el catálogo pasa a dos columnas y la navegación a una
fila con scroll). Las fotos que no cargan se reemplazan por una huella.

## Comandos

```bash
cd frontend
npm install        # la primera vez
npm run dev        # http://localhost:5173, con el backend corriendo en :8080
npm run lint       # ESLint (lo corre la CI)
npm run build      # TypeScript + build de producción en dist/ (lo corre la CI)
```

## Cómo agregar una pantalla

1. Si usa un endpoint nuevo, agregar sus tipos en `api/tipos.ts` y la función en `api/servicios.ts`.
2. Crear la página en `paginas/` (o en la carpeta del rol). Para traer datos, `useCarga`; para un
   formulario, `useEnvio` y los componentes de `componentes/Formulario.tsx`.
3. Agregar la ruta en `App.tsx`, envuelta en `<Protegida roles={[...]}>` si necesita sesión.
4. Si va en el menú, sumar el enlace en `componentes/Diseno.tsx` para los roles que corresponda.
5. Correr `npm run lint` y `npm run build` antes de subir.
