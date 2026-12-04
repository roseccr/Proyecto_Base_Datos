BEGIN;

-- 1. Categorías
INSERT INTO categorias (nombre, descripcion) VALUES
    ('Programación y Software', 'Libros sobre lenguajes, bases de datos, algoritmos y desarrollo'),
    ('Ciencias e Ingeniería', 'Textos de matemáticas, física, circuitos y análisis cuantitativo'),
    ('Literatura y Narrativa', 'Novelas, cuentos, ensayo y obras literarias clásicas y contemporáneas');

-- 2. Usuarios
INSERT INTO usuarios (nombre, correo, tipo_usuario, estado) VALUES
    ('Ana Sofía Navarro', 'ana.navarro@unison.mx', 'ESTUDIANTE', 'ACTIVO'),
    ('Carlos Mendoza Ruiz', 'carlos.mendoza@unison.mx', 'DOCENTE', 'ACTIVO'),
    ('Valeria Paredes Soto', 'valeria.paredes@correo.com', 'EXTERNO', 'SUSPENDIDO'),
    ('Diego Alonso Vega', 'diego.vega@unison.mx', 'ESTUDIANTE', 'ACTIVO');

-- 3. Libros
-- libros_disponibles refleja la disponibilidad tras los préstamos activos/vencidos
-- que se insertan a continuación.
INSERT INTO libros (isbn, titulo, autor, anio_publicacion, id_categoria, cantidad_libros, libros_disponibles) VALUES
    ('978-0134685991', 'Effective Java', 'Joshua Bloch', 2018, 1, 5, 4),
    ('978-0132350884', 'Clean Code', 'Robert C. Martin', 2008, 1, 4, 4),
    ('978-0073529363', 'Fundamentos de Circuitos Eléctricos', 'Charles K. Alexander', 2013, 2, 6, 5),
    ('978-0307474728', 'Cien años de soledad', 'Gabriel García Márquez', 1967, 3, 3, 2);

-- 4. Préstamos
-- Préstamo 1: ACTIVO (Ana Sofía lleva Effective Java)
-- Préstamo 2: DEVUELTO (Carlos devolvió Clean Code a tiempo)
-- Préstamo 3: VENCIDO (Valeria tiene un préstamo vencido con Cien años de soledad y Circuitos)
INSERT INTO prestamos (id_usuario, fecha_prestamo, fecha_limite, estado) VALUES
    (1, CURRENT_DATE - INTERVAL '3 days', CURRENT_DATE + INTERVAL '7 days', 'ACTIVO'),
    (2, CURRENT_DATE - INTERVAL '15 days', CURRENT_DATE - INTERVAL '5 days', 'DEVUELTO'),
    (3, CURRENT_DATE - INTERVAL '20 days', CURRENT_DATE - INTERVAL '6 days', 'VENCIDO');

-- 5. Detalle de Préstamo
INSERT INTO detalle_prestamo (id_prestamo, id_libro, fecha_devolucion_real, estado_devolucion) VALUES
    (1, 1, NULL, NULL),
    (2, 2, CURRENT_DATE - INTERVAL '6 days', 'BUENO'),
    (3, 4, NULL, NULL),
    (3, 3, NULL, NULL);

-- 6. Multas
INSERT INTO multas (id_prestamo, monto, motivo, estado_pago) VALUES
    (3, 120.00, 'RETRASO', 'PENDIENTE');

COMMIT;