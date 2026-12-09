-- =====================================================================
-- Datos de prueba (desarrollo y demo)
-- =====================================================================
-- * Se cargan con el perfil "dev" (ver application-dev.yml) y en la demo de Render,
--   que los pide con la variable SPRING_FLYWAY_LOCATIONS. En una producción real, no.
-- * Es una migración "repetible" (R__): Flyway la vuelve a correr cada vez que
--   este archivo cambia. Por eso empieza vaciando las tablas: si lo modifican,
--   al reiniciar la app los datos de prueba se recargan desde cero (también en la demo).
-- * Contraseña de todos los usuarios: adoptar123 (hash BCrypt)
-- * Fotos: WordPress Photo Directory, licencia CC0 (ver docs/datos-de-prueba.md)
-- =====================================================================

TRUNCATE usuarios, adoptantes, refugios, mascotas, fotos_mascota, preguntas,
         solicitudes, respuestas, entrevistas, adopciones, notificaciones
    RESTART IDENTITY CASCADE;


-- Usuarios ------------------------------------------------------------
INSERT INTO usuarios (email, password_hash, nombre, telefono, rol) VALUES
    ('admin@adoptar.test',         '$2b$10$p5BzSmRf7mY7aSN1y1Fn9OdJeNutM/17R/0Y9IT6LFDnwH6X2nzlO', 'Administración AdoptAR', NULL,           'ADMIN'),
    ('refugio.sur@adoptar.test',   '$2b$10$p5BzSmRf7mY7aSN1y1Fn9OdJeNutM/17R/0Y9IT6LFDnwH6X2nzlO', 'Refugio Sur',            '11 4000-1000', 'REFUGIO'),
    ('patitas.oeste@adoptar.test', '$2b$10$p5BzSmRf7mY7aSN1y1Fn9OdJeNutM/17R/0Y9IT6LFDnwH6X2nzlO', 'Patitas del Oeste',      '11 4000-2000', 'REFUGIO'),
    ('ana@adoptar.test',           '$2b$10$p5BzSmRf7mY7aSN1y1Fn9OdJeNutM/17R/0Y9IT6LFDnwH6X2nzlO', 'Ana Gómez',              '11 5000-1000', 'ADOPTANTE'),
    ('bruno@adoptar.test',         '$2b$10$p5BzSmRf7mY7aSN1y1Fn9OdJeNutM/17R/0Y9IT6LFDnwH6X2nzlO', 'Bruno Díaz',             '11 5000-2000', 'ADOPTANTE'),
    ('huellas.cba@adoptar.test',   '$2b$10$p5BzSmRf7mY7aSN1y1Fn9OdJeNutM/17R/0Y9IT6LFDnwH6X2nzlO', 'Huellas Cordobesas',     '351 400-3000', 'REFUGIO');


-- Refugios: dos verificados (en provincias distintas, para probar el filtro y la
-- compatibilidad por ubicación) y uno pendiente (sirve para probar la regla 11)
INSERT INTO refugios (usuario_id, razon_social, cuit, descripcion, direccion, provincia, localidad, estado_verificacion)
SELECT id, 'Asociación Civil Refugio Sur', '30-71234567-1',
       'Rescatamos perros y gatos de la zona sur desde 2015.',
       'Av. Ejemplo 1234', 'Buenos Aires', 'Quilmes', 'VERIFICADO'
FROM usuarios WHERE email = 'refugio.sur@adoptar.test';

INSERT INTO refugios (usuario_id, razon_social, cuit, descripcion, direccion, provincia, localidad, estado_verificacion)
SELECT id, 'Patitas del Oeste', '30-79876543-2',
       'Red de hogares de tránsito del oeste del conurbano.',
       NULL, 'Buenos Aires', 'Morón', 'PENDIENTE'
FROM usuarios WHERE email = 'patitas.oeste@adoptar.test';

INSERT INTO refugios (usuario_id, razon_social, cuit, descripcion, direccion, provincia, localidad, estado_verificacion)
SELECT id, 'Huellas Cordobesas', '30-71555666-3',
       'Grupo de voluntarios que rescata perros y gatos en la ciudad de Córdoba y alrededores.',
       'Bv. San Juan 1500', 'Córdoba', 'Córdoba', 'VERIFICADO'
FROM usuarios WHERE email = 'huellas.cba@adoptar.test';


-- Adoptantes: Ana tiene el perfil completo. Bruno no tiene fila acá,
-- así que todavía no puede enviar solicitudes (regla 4).
INSERT INTO adoptantes (usuario_id, fecha_nacimiento, provincia, localidad, tipo_vivienda, tiene_patio, otras_mascotas)
SELECT id, DATE '1995-04-12', 'Buenos Aires', 'Lanús', 'CASA', TRUE, FALSE
FROM usuarios WHERE email = 'ana@adoptar.test';


-- Mascotas del Refugio Sur (Mora está en un hogar de tránsito en otra localidad).
-- El orden importa: Lola, Toto, Simón y Mora quedan con los ids 1 a 4.
INSERT INTO mascotas (refugio_id, nombre, especie, raza, sexo, tamanio, fecha_nac_aprox,
                      castrado, vacunado, desparasitado, descripcion, provincia, localidad)
SELECT r.usuario_id, m.nombre, m.especie, m.raza, m.sexo, m.tamanio, m.fecha_nac::date,
       m.castrado, m.vacunado, m.desparasitado, m.descripcion, 'Buenos Aires', m.localidad
FROM refugios r
CROSS JOIN (VALUES
    ('Lola',  'PERRO', 'Mestiza',       'HEMBRA', 'MEDIANO', '2023-03-01', TRUE,  TRUE,  TRUE, 'Muy cariñosa, se lleva bien con chicos.',        'Quilmes'),
    ('Toto',  'PERRO', 'Mestizo',       'MACHO',  'GRANDE',  '2021-08-15', TRUE,  TRUE,  TRUE, 'Tranquilo, ideal para una casa con patio.',      'Quilmes'),
    ('Simón', 'GATO',  'Común europeo', 'MACHO',  'CHICO',   '2024-01-10', FALSE, TRUE,  TRUE, 'Juguetón y curioso.',                            'Quilmes'),
    ('Mora',  'GATO',  NULL,            'HEMBRA', 'CHICO',   NULL,         TRUE,  FALSE, TRUE, 'Rescatada de la calle, todavía un poco tímida.', 'Bernal'),
    ('Pirata', 'PERRO', 'Mestizo',      'MACHO',  'CHICO',   '2024-06-01', FALSE, TRUE,  TRUE, 'Blanco con un parche negro en el ojo. Curioso y muy compañero.', 'Quilmes'),
    ('Copito', 'OTRO',  'Conejo enano', 'MACHO',  'CHICO',   '2025-02-01', TRUE,  TRUE,  TRUE, 'Conejo tranquilo, ideal para departamento. Necesita un rato por día para correr suelto.', 'Quilmes')
) AS m (nombre, especie, raza, sexo, tamanio, fecha_nac, castrado, vacunado, desparasitado, descripcion, localidad)
WHERE r.cuit = '30-71234567-1';

-- Mascotas de Huellas Cordobesas (Coco está en un hogar de tránsito en Villa Carlos Paz).
-- Este refugio no tiene cuestionario: sirve para probar una solicitud sin preguntas.
INSERT INTO mascotas (refugio_id, nombre, especie, raza, sexo, tamanio, fecha_nac_aprox,
                      castrado, vacunado, desparasitado, descripcion, provincia, localidad)
SELECT r.usuario_id, m.nombre, m.especie, m.raza, m.sexo, m.tamanio, m.fecha_nac::date,
       m.castrado, m.vacunado, m.desparasitado, m.descripcion, 'Córdoba', m.localidad
FROM refugios r
CROSS JOIN (VALUES
    ('Luna', 'PERRO', 'Mestiza',       'HEMBRA', 'GRANDE',  '2020-09-10', TRUE,  TRUE, TRUE, 'Grandota y tranquila. Ideal para una casa con patio; se lleva bien con otros perros.', 'Córdoba'),
    ('Coco', 'PERRO', 'Mestizo',       'MACHO',  'MEDIANO', '2022-11-20', TRUE,  TRUE, TRUE, 'Muy activo: le encanta salir a caminar y ya sabe pasear con arnés.', 'Villa Carlos Paz'),
    ('Pepa', 'GATO',  'Común europeo', 'HEMBRA', 'MEDIANO', '2021-05-15', TRUE,  TRUE, TRUE, 'Adulta, mimosa y tranquila. Busca un hogar sin mucho ruido.', 'Córdoba'),
    ('Tito', 'GATO',  'Común europeo', 'MACHO',  'CHICO',   '2026-07-01', FALSE, TRUE, TRUE, 'Cachorro juguetón de patitas blancas. Se entrega con compromiso de castración.', 'Córdoba')
) AS m (nombre, especie, raza, sexo, tamanio, fecha_nac, castrado, vacunado, desparasitado, descripcion, localidad)
WHERE r.cuit = '30-71555666-3';

-- Fotos reales (versión de 768 px de ancho). Lola tiene dos para probar la galería de la ficha.
INSERT INTO fotos_mascota (mascota_id, url, orden)
SELECT m.id, f.url, f.orden
FROM mascotas m
JOIN (VALUES
    ('Lola',   'https://pd.w.org/2026/04/29169dcfc9cee2f73.49973704-768x1365.jpeg', 0),
    ('Lola',   'https://pd.w.org/2026/04/94369dbb7efe310b4.03840693-768x1365.jpeg', 1),
    ('Toto',   'https://pd.w.org/2024/06/285665d8f286f5168.29532489-768x1024.jpeg', 0),
    ('Simón',  'https://pd.w.org/2026/04/5769e1f42e75f663.34995171-768x768.jpeg',   0),
    ('Mora',   'https://pd.w.org/2024/11/84567385f1b60ee75.18638919-768x576.jpg',   0),
    ('Pirata', 'https://pd.w.org/2025/09/10068b93dfc6c1225.84550413-768x1024.jpg',  0),
    ('Copito', 'https://pd.w.org/2026/11/5586afa0bcca56f04.62714613-768x1024.jpeg', 0),
    ('Luna',   'https://pd.w.org/2026/03/34269bac3cbd81a70.88623509-768x1024.jpg',  0),
    ('Coco',   'https://pd.w.org/2024/03/41266001aa02474d4.73036431-768x1024.jpeg', 0),
    ('Pepa',   'https://pd.w.org/2022/11/2416364cade3dc356.44792885-768x1152.jpg',  0),
    ('Tito',   'https://pd.w.org/2025/03/42667c89b06635872.73103504-768x1024.jpeg', 0)
) AS f (nombre, url, orden) ON f.nombre = m.nombre;


-- Cuestionario del Refugio Sur
INSERT INTO preguntas (refugio_id, texto, tipo, obligatoria, orden)
SELECT r.usuario_id, p.texto, p.tipo, p.obligatoria, p.orden
FROM refugios r
CROSS JOIN (VALUES
    ('¿Por qué querés adoptar?',                         'TEXTO',  TRUE,  1),
    ('¿Todas las personas con las que vivís están de acuerdo?', 'SI_NO',  TRUE,  2),
    ('¿Cuántas horas por día estaría sola la mascota?',  'NUMERO', TRUE,  3),
    ('¿Tuviste mascotas antes? Contanos.',               'TEXTO',  FALSE, 4)
) AS p (texto, tipo, obligatoria, orden)
WHERE r.cuit = '30-71234567-1';


-- Una solicitud en curso: Ana quiere adoptar a Lola
INSERT INTO solicitudes (mascota_id, adoptante_id, estado)
SELECT m.id, a.usuario_id, 'ENVIADA'
FROM mascotas m
CROSS JOIN adoptantes a
JOIN usuarios u ON u.id = a.usuario_id
WHERE m.nombre = 'Lola' AND u.email = 'ana@adoptar.test';

INSERT INTO respuestas (solicitud_id, pregunta_id, valor)
SELECT s.id, p.id, r.valor
FROM solicitudes s
JOIN mascotas m  ON m.id = s.mascota_id
JOIN preguntas p ON p.refugio_id = m.refugio_id
JOIN (VALUES
    (1, 'Siempre quise un perro y ahora tengo una casa con patio.'),
    (2, 'SI'),
    (3, '4'),
    (4, 'Tuve una perra durante 12 años.')
) AS r (orden, valor) ON r.orden = p.orden
WHERE m.nombre = 'Lola';

INSERT INTO notificaciones (usuario_id, tipo, mensaje)
SELECT id, 'SOLICITUD_RECIBIDA', 'Recibiste una nueva solicitud de adopción para Lola'
FROM usuarios WHERE email = 'refugio.sur@adoptar.test';
