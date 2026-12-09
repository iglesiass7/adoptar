# Datos de prueba

Los carga la migración repetible
[`R__datos_demo.sql`](../backend/src/main/resources/db/demo/R__datos_demo.sql): al correr en tu compu
(perfil `dev`) y en la demo de Render (variable `SPRING_FLYWAY_LOCATIONS`). Los tests no los usan:
cada test arma sus propios datos.

## Cuentas

Todas tienen la contraseña **`adoptar123`**. En la pantalla Ingresar hay botones para entrar directo
como adoptante (Ana), refugio (Refugio Sur) y administración.

| Usuario | Rol | Para qué sirve |
| --- | --- | --- |
| `admin@adoptar.test` | Administrador | Verificar refugios y administrar cuentas |
| `refugio.sur@adoptar.test` | Refugio verificado | Tiene 6 mascotas, cuestionario de 4 preguntas y una solicitud recibida |
| `huellas.cba@adoptar.test` | Refugio verificado | Tiene 4 mascotas en Córdoba y no tiene cuestionario (la solicitud se envía sin preguntas) |
| `patitas.oeste@adoptar.test` | Refugio pendiente | Todavía no puede publicar (regla 11): sirve para probar la verificación |
| `ana@adoptar.test` | Adoptante con perfil | Tiene una solicitud enviada por Lola |
| `bruno@adoptar.test` | Adoptante sin perfil | Sirve para probar el camino completo: completar el perfil y enviar la primera solicitud |

## Mascotas

| Mascota | Especie | Refugio | Dónde está | Para probar |
| --- | --- | --- | --- | --- |
| Lola | Perra mestiza mediana | Refugio Sur | Quilmes, Buenos Aires | Tiene dos fotos (galería) y la solicitud de Ana |
| Toto | Perro mestizo grande | Refugio Sur | Quilmes, Buenos Aires | Compatibilidad según vivienda y patio |
| Simón | Gato chico | Refugio Sur | Quilmes, Buenos Aires | No está castrado |
| Mora | Gata chica | Refugio Sur | Bernal, Buenos Aires | Edad desconocida y en otra localidad (hogar de tránsito) |
| Pirata | Perro mestizo chico | Refugio Sur | Quilmes, Buenos Aires | — |
| Copito | Conejo | Refugio Sur | Quilmes, Buenos Aires | La especie "Otro" |
| Luna | Perra mestiza grande | Huellas Cordobesas | Córdoba, Córdoba | Otra provincia: baja la compatibilidad por ubicación |
| Coco | Perro mestizo mediano | Huellas Cordobesas | Villa Carlos Paz, Córdoba | Hogar de tránsito en otra localidad |
| Pepa | Gata adulta | Huellas Cordobesas | Córdoba, Córdoba | — |
| Tito | Gatito | Huellas Cordobesas | Córdoba, Córdoba | Edad "menos de 1 año" |

## Cómo volver a cargarlos desde cero

La migración empieza vaciando **todas** las tablas (`TRUNCATE`) y Flyway la vuelve a correr cada vez
que el archivo cambia. Entonces:

- **En tu compu:** cualquier cambio en el archivo hace que se recarguen al reiniciar el backend. Para
  borrar todo sin tocar el archivo: `docker compose down -v` y `docker compose up -d` (se crea una base
  vacía y se carga de nuevo).
- **En la demo de Render:** un cambio en el archivo (aunque sea un comentario) recarga los datos en el
  siguiente deploy. **Se pierde todo lo que se haya creado en la demo**: cuentas nuevas, solicitudes,
  mascotas publicadas. Conviene hacerlo antes de la defensa, así se arranca con los datos limpios.
- **Ojo con la regla 14:** la solicitud de Ana por Lola queda con la fecha en que se cargaron los
  datos. Si pasan más de 30 días sin recargarlos, la tarea de las 3 de la mañana la vence (si la API
  está despierta a esa hora) y aparece como «Vencida».

## Fotos

Las fotos son del [WordPress Photo Directory](https://wordpress.org/photos/) y tienen licencia
**CC0** (dominio público): se pueden usar sin pedir permiso ni citar al autor. Igual dejamos el
crédito. Se usan las versiones de 768 px de ancho, directamente desde su servidor (`pd.w.org`).

| Mascota | Foto | Autor |
| --- | --- | --- |
| Lola | [29169dcfc9](https://wordpress.org/photos/photo/29169dcfc9/) y [94369dbb7e](https://wordpress.org/photos/photo/94369dbb7e/) | Faisal Ahammad |
| Toto | [285665d8f2](https://wordpress.org/photos/photo/285665d8f2/) | Yam B Chhetri |
| Simón | [5769e1f42e](https://wordpress.org/photos/photo/5769e1f42e/) | miteshdudhat |
| Mora | [84567385f1](https://wordpress.org/photos/photo/84567385f1/) | Mutebi Ivan Junior |
| Pirata | [10068b93df](https://wordpress.org/photos/photo/10068b93df/) | shirishpoudel07 |
| Copito | [5586afa0bc](https://wordpress.org/photos/photo/5586afa0bc/) | Justin Alvarado |
| Luna | [34269bac3c](https://wordpress.org/photos/photo/34269bac3c/) | Orianna Radomile |
| Coco | [41266001aa](https://wordpress.org/photos/photo/41266001aa/) | neusitas |
| Pepa | [2416364cad](https://wordpress.org/photos/photo/2416364cad/) | vatoyiit |
| Tito | [42667c89b0](https://wordpress.org/photos/photo/42667c89b0/) | Bigul Malayi |

Para cambiar una foto desde la app: entrar como el refugio dueño, **Editar** la mascota y pegar otro
link en Fotos. El link tiene que ser de la imagen (empieza con `http://` o `https://`), no de la
página donde está.
