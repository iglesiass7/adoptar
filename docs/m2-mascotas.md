# M2 · Catálogo de mascotas

Publicación de mascotas por parte de los refugios verificados, búsqueda pública con filtros, ficha,
edición y baja lógica. Código en `backend/src/main/java/com/adoptar/mascotas`.
Tablas: `mascotas` y `fotos_mascota`.

## Casos de uso

| CU | Nombre | Actor | Endpoint |
| --- | --- | --- | --- |
| CU-06 | Publicar una mascota | Refugio verificado | `POST /api/v1/mascotas` |
| CU-07 | Buscar y filtrar mascotas | Visitante | `GET /api/v1/mascotas` |
| CU-08 | Ver la ficha de una mascota | Visitante | `GET /api/v1/mascotas/{id}` |
| CU-09 | Editar una mascota publicada | Refugio dueño | `PUT /api/v1/mascotas/{id}` |
| CU-10 | Dar de baja una mascota | Refugio dueño | `DELETE /api/v1/mascotas/{id}` |
| CU-11 | Marcar mascota como favorita | Adoptante | Opcional, no se hizo |

```mermaid
flowchart LR
    visitante(["👤 Visitante"])
    refugio(["🏠 Refugio"])
    adoptante(["👤 Adoptante"])

    subgraph M2 ["M2 · Catálogo de mascotas"]
        cu06(["CU-06 Publicar una mascota"])
        cu07(["CU-07 Buscar y filtrar mascotas"])
        cu08(["CU-08 Ver la ficha de una mascota"])
        cu09(["CU-09 Editar una mascota"])
        cu10(["CU-10 Dar de baja una mascota"])
        cu11(["CU-11 Marcar como favorita"])
    end

    visitante --- cu07
    visitante --- cu08
    refugio --- cu06
    refugio --- cu09
    refugio --- cu10
    adoptante --- cu11

    classDef opcional stroke-dasharray: 6 4,color:#777777
    class cu11 opcional
```

## Diagrama de clases

```mermaid
classDiagram
    direction LR

    class EntidadAuditada {
        <<abstract>>
        Instant createdAt
        Instant updatedAt
    }

    class Mascota {
        Long id
        Long refugioId
        String nombre
        Especie especie
        String raza
        Sexo sexo
        Tamanio tamanio
        LocalDate fechaNacAprox
        boolean castrado
        boolean vacunado
        boolean desparasitado
        String descripcion
        String provincia
        String localidad
        EstadoMascota estado
        +publicar(refugioId, datos)$ Mascota
        +actualizar(datos)
        +reservar()
        +marcarAdoptada()
        +liberar()
        +darDeBaja() boolean
        +perteneceA(refugioId) boolean
        +edadAproxEnAnios() Integer
        +urlsDeFotos() List~String~
    }

    class FotoMascota {
        Long id
        String url
        short orden
    }

    class DatosMascota {
        <<record>>
        nombre, especie, raza, sexo, tamanio
        fechaNacAprox, castrado, vacunado, desparasitado
        descripcion, provincia, localidad
        List~String~ fotos
    }

    class EstadoMascota {
        <<enumeration>>
        DISPONIBLE
        RESERVADA
        ADOPTADA
        NO_DISPONIBLE
        +siguientes() Set~EstadoMascota~
        +puedePasarA(destino) boolean
    }

    class Especie {
        <<enumeration>>
        PERRO
        GATO
        OTRO
    }
    class Sexo {
        <<enumeration>>
        MACHO
        HEMBRA
    }
    class Tamanio {
        <<enumeration>>
        CHICO
        MEDIANO
        GRANDE
    }

    class MascotaDadaDeBajaEvent {
        <<record>>
        Long mascotaId
    }

    class MascotaSpecs {
        +segun(filtro)$ Specification~Mascota~
        +enEstado(estado)$
        +deEspecie(especie)$
        +enProvincia(provincia)$
        +conEdadMaxima(anios)$
        +delRefugio(refugioId)$
    }

    EntidadAuditada <|-- Mascota
    EntidadAuditada <|-- FotoMascota
    Mascota "1" *-- "1..10" FotoMascota : fotos
    Mascota --> EstadoMascota
    Mascota --> Especie
    Mascota --> Sexo
    Mascota --> Tamanio
    Mascota ..> DatosMascota : se publica y se edita con
    MascotaSpecs ..> Mascota : arma las búsquedas de
```

Capas del módulo, de afuera hacia adentro:

| Capa | Clases |
| --- | --- |
| Controller | `MascotaController` |
| Service | `MascotaService` |
| Repository | `MascotaRepository` (con `JpaSpecificationExecutor`) y `MascotaSpecs` |
| Dominio | `Mascota`, `FotoMascota`, `DatosMascota`, `EstadoMascota`, `Especie`, `Sexo`, `Tamanio`, `MascotaDadaDeBajaEvent` y las excepciones `RefugioNoVerificadoException`, `MascotaSinFotoException` y `CambioDeEstadoInvalidoException` |

## Ciclo de vida de la mascota

```mermaid
stateDiagram-v2
    [*] --> DISPONIBLE: CU-06 publicar
    DISPONIBLE --> RESERVADA: M3 aprueba una solicitud (regla 7)
    RESERVADA --> ADOPTADA: M3 registra la entrega (regla 8)
    RESERVADA --> DISPONIBLE: M3 cancela la adopción aprobada (regla 9)
    DISPONIBLE --> NO_DISPONIBLE: CU-10 baja del refugio (regla 12)
    RESERVADA --> NO_DISPONIBLE: CU-10 baja del refugio (regla 12)
    ADOPTADA --> [*]
    NO_DISPONIBLE --> [*]
```

M2 solo maneja dos transiciones por su cuenta: nacer `DISPONIBLE` y la baja. Las otras las dispara M3
llamando a `reservar()`, `marcarAdoptada()` y `liberar()`. Cualquier otra transición lanza
`CambioDeEstadoInvalidoException` (409): por ejemplo, adoptar una mascota que no estaba reservada.

## La búsqueda (CU-07)

`GET /api/v1/mascotas` es público. Todos los parámetros son opcionales:

| Parámetro | Qué filtra | Por defecto |
| --- | --- | --- |
| `especie` | `PERRO`, `GATO` u `OTRO` | Todas |
| `tamanio` | `CHICO`, `MEDIANO` o `GRANDE` | Todos |
| `sexo` | `MACHO` o `HEMBRA` | Todos |
| `provincia` | Provincia donde está la mascota, sin importar mayúsculas | Todas |
| `edadMaxAnios` | Edad máxima en años. Las de edad desconocida quedan afuera | Sin límite |
| `refugioId` | Solo las de ese refugio (lo usan el perfil público y el panel) | Todos |
| `soloDisponibles` | `false` también muestra reservadas, adoptadas y dadas de baja | `true` |
| `pagina`, `porPagina` | Paginación, empezando en 0 | 0 y 20 (máximo 100) |

Devuelve `Pagina<MascotaResumenResponse>` ordenada de la más nueva a la más vieja. Cada filtro es una
`Specification` y se combinan solo los que vienen (patrón Specification, ver
[decisiones de diseño](decisiones-de-diseno.md#24-specification-la-búsqueda-con-filtros)).

## Reglas de negocio y dónde se controlan

| Regla | Dónde |
| --- | --- |
| Regla 11: solo un refugio verificado publica | `MascotaService.publicar` consulta `refugio.puedePublicar()` y lanza `RefugioNoVerificadoException` (409) |
| Regla 13: al menos una foto y las tres respuestas de salud | `DatosMascotaRequest` (`@NotEmpty` en fotos, hasta 10 y con `http://` o `https://`; `@NotNull` en salud: 400), `Mascota.aplicar` (`MascotaSinFotoException`, 409) y columnas `NOT NULL` |
| Regla 12: no se borra, se da de baja | `Mascota.darDeBaja` pasa a `NO_DISPONIBLE` y `MascotaService` publica `MascotaDadaDeBajaEvent` para que M3 cancele las solicitudes activas |
| Reglas 7, 8 y 9: los cambios que dispara M3 | `Mascota.reservar`, `marcarAdoptada` y `liberar`, validados por `EstadoMascota.puedePasarA` |
| Solo el refugio que la publicó la edita o la da de baja | `MascotaService.buscarDelRefugio` (`AccesoDenegadoException`, 403) |
| El estado y el refugio no los decide el cliente | `DatosMascotaRequest` no tiene esos campos: el refugio sale del token y la mascota siempre nace `DISPONIBLE` |
| Si no se indica dónde está, se toma la ubicación del refugio | `DatosMascotaRequest.aDominio(provinciaDelRefugio, localidadDelRefugio)` |
| Una mascota adoptada no se da de baja; darla de baja dos veces no falla | `EstadoMascota` (`ADOPTADA` es final) y `Mascota.darDeBaja` (devuelve `false` si ya estaba de baja) |
| Ver es público; publicar, editar y dar de baja es solo para refugios | `SecurityConfig` |

Los tests: `PublicarMascotaTests`, `EditarYDarDeBajaMascotaTests`, `BuscarMascotasTests` (de punta a
punta, con PostgreSQL real) y `MascotaTest` (unitario del dominio).

## Decisiones de diseño

- **Specification para los filtros.** Siete filtros opcionales combinables darían decenas de métodos
  derivados de Spring Data. Con `MascotaSpecs` cada filtro es un método chico y la búsqueda es una
  sola consulta paginada.
- **El estado como enum con sus transiciones** (patrón State), igual que `EstadoSolicitud`: la mascota
  rechaza sola cualquier cambio que no esté en el diagrama.
- **La edad no se guarda: se calcula.** Se guarda la fecha de nacimiento aproximada y
  `edadAproxEnAnios()` calcula la edad del día. Una edad guardada quedaría vieja al año.
- **Fotos como lista de URLs, de 1 a 10.** La primera es la principal (la que se ve en el catálogo).
  Al editar se reemplazan todas, en el orden en que llegan. Se guarda el link, nunca la imagen.
- **El refugio se referencia por id** (`refugioId`), sin relación JPA: M2 no depende del mapeo de M4.
  Cuando hace falta la razón social o la ubicación, se la pide a `refugioService`.
- **La baja se avisa con un evento.** M2 no conoce a M3 (M3 ya depende de M2; llamarlo sería un ciclo).
  Publica `MascotaDadaDeBajaEvent` y M3 cancela las solicitudes activas en la misma transacción.
- **Dos DTO de salida:** `MascotaResumenResponse` para las tarjetas del catálogo (con la foto
  principal) y `MascotaFichaResponse` para la ficha completa (todas las fotos y el refugio).

## Cómo interactúa con los otros módulos

- **M4 · Refugios:** `MascotaService` usa `refugioService.obtener(refugioId)` para controlar la
  verificación (regla 11), completar la ubicación por defecto y mostrar la razón social en la ficha.
- **M3 · Solicitudes:** `SolicitudService` obtiene la mascota con `MascotaService.obtener` y le
  cambia el estado con `reservar()`, `marcarAdoptada()` y `liberar()`. M3 escucha
  `MascotaDadaDeBajaEvent` para la regla 12.
- **M1 · Usuarios:** usa `Pagina<T>` (que está en `usuarios.dto`) para los listados.

## Límites conocidos

- Las fotos son links: no hay subida de archivos ni se controla que el link sea realmente una imagen
  (el front muestra una huella si no carga).
- No se filtra por localidad, solo por provincia (alcanza para el enunciado).
- CU-11 (favoritas) es opcional y no se hizo.
