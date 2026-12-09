# Documentación

## Para entender el sistema

| Documento | Qué tiene |
| --- | --- |
| [decisiones-de-diseno.md](decisiones-de-diseno.md) | **Informe de decisiones de diseño:** arquitectura, patrones (State, Observer, Strategy, Specification), persistencia, transacciones, seguridad, API, frontend, tests y límites conocidos |
| [casos-de-uso.md](casos-de-uso.md) | **Casos de uso:** diagramas por actor, los 28 del enunciado con su estado, endpoint y pantalla, las 15 reglas de negocio con dónde se controlan y los tres casos detallados (CU-13, CU-18 y CU-20) |
| [modelo.md](modelo.md) | **Modelo del sistema:** módulos y capas, diagrama de clases del dominio, ciclos de vida, base de datos (DER) y diagramas de secuencia |

## Por módulo

| Documento | Qué tiene |
| --- | --- |
| [m1-usuarios.md](m1-usuarios.md) | M1 · Usuarios y acceso: registro, login con JWT, perfil del adoptante y cuentas |
| [m2-mascotas.md](m2-mascotas.md) | M2 · Catálogo de mascotas: publicación, búsqueda con filtros, ficha y baja |
| [m3-solicitudes.md](m3-solicitudes.md) | M3 · Solicitudes: cuestionario, estados, entrevista, aprobación, entrega y expiración |
| [m4-refugios.md](m4-refugios.md) | M4 · Refugios: perfil público, panel y verificación |
| [m5-notificaciones.md](m5-notificaciones.md) | M5 · Notificaciones: avisos por eventos y bandeja |
| [frontend.md](frontend.md) | El frontend: pantallas por rol, cómo habla con la API, sesión y cómo agregar una pantalla |

## Para trabajar con el proyecto

| Documento | Qué tiene |
| --- | --- |
| [datos-de-prueba.md](datos-de-prueba.md) | Cuentas, mascotas de ejemplo, cómo reiniciar los datos y créditos de las fotos |
| [deploy.md](deploy.md) | Cómo está publicada la app (Render + Neon) y cómo se publica cada cambio |
| [propuesta.pdf](propuesta.pdf) | Propuesta presentada a la cátedra: alcance, stack, arquitectura y plan de trabajo |

## Por dónde empezar

Para la defensa, este orden cuenta la historia completa:

1. **[casos-de-uso.md](casos-de-uso.md)**: qué hace el sistema y para quién.
2. **[modelo.md](modelo.md)**: cómo está armado (módulos, clases, estados y base).
3. **[decisiones-de-diseno.md](decisiones-de-diseno.md)**: por qué está armado así. Las reglas 7, 9 y
   12 y la aprobación atómica de CU-18 son lo que más conviene mostrar.

Los diagramas están en [Mermaid](https://mermaid.js.org/): GitHub los muestra como imágenes al abrir
cada archivo.
