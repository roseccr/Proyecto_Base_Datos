
-- intentar insertar una categoría con nombre repetido
-- Esperado: ERROR por violación de restricción UNIQUE en categorias.nombre
BEGIN;
INSERT INTO categorias (nombre, descripcion)
VALUES ('Programación y Software', 'Duplicado de prueba');
ROLLBACK;

-- intentar insertar un usuario con correo repetido
-- Esperado: ERROR por violación de restricción UNIQUE en usuarios.correo
BEGIN;
INSERT INTO usuarios (nombre, correo, tipo_usuario, estado)
VALUES ('Otro Usuario', 'ana.navarro@unison.mx', 'ESTUDIANTE', 'ACTIVO');
ROLLBACK;


-- CHECK: libros_disponibles mayor que cantidad_libros
-- Esperado: ERROR por violación de chk_libros_disponibles
BEGIN;
INSERT INTO libros (isbn, titulo, autor, anio_publicacion, id_categoria, cantidad_libros, libros_disponibles)
VALUES ('978-0000000001', 'Libro Inválido', 'Autor Prueba', 2024, 1, 3, 5);
ROLLBACK;


-- CHECK: fecha_limite anterior a fecha_prestamo
-- Esperado: ERROR por violación de chk_prestamo_fechas
BEGIN;
INSERT INTO prestamos (id_usuario, fecha_prestamo, fecha_limite, estado)
VALUES (1, CURRENT_DATE, CURRENT_DATE - INTERVAL '2 days', 'ACTIVO');
ROLLBACK;

-- CHECK: monto de multa menor o igual a 0
-- Esperado: ERROR por violación de chk_multa_monto
BEGIN;
INSERT INTO multas (id_prestamo, monto, motivo, estado_pago)
VALUES (1, 0.00, 'RETRASO', 'PENDIENTE');
ROLLBACK;
  
-- ------------------------------------------------------------
-- 6. Prueba FOREIGN KEY: insertar préstamo con id_usuario inexistente
-- Esperado: ERROR por violación de fk_prestamos_usuario
-- ------------------------------------------------------------
BEGIN;
INSERT INTO prestamos (id_usuario, fecha_prestamo, fecha_limite, estado)
VALUES (9999, CURRENT_DATE, CURRENT_DATE + INTERVAL '7 days', 'ACTIVO');
ROLLBACK;

-- ------------------------------------------------------------
-- 7. Prueba ON DELETE RESTRICT: intentar borrar una categoría con libros
-- Esperado: ERROR por violación de fk_libros_categoria
-- ------------------------------------------------------------
BEGIN;
DELETE FROM categorias WHERE id_categoria = 1;
ROLLBACK;

-- ------------------------------------------------------------
-- 8. Ejemplo de transacción válida con COMMIT:
-- Registrar un préstamo nuevo y descontar 1 ejemplar disponible de 'Clean Code' (id_libro = 2)
-- ------------------------------------------------------------
BEGIN;

INSERT INTO prestamos (id_usuario, fecha_prestamo, fecha_limite, estado)
VALUES (4, CURRENT_DATE, CURRENT_DATE + INTERVAL '7 days', 'ACTIVO');

INSERT INTO detalle_prestamo (id_prestamo, id_libro, fecha_devolucion_real, estado_devolucion)
VALUES (currval(pg_get_serial_sequence('prestamos', 'id_prestamo')), 2, NULL, NULL);

UPDATE libros
SET libros_disponibles = libros_disponibles - 1
WHERE id_libro = 2;

COMMIT;

-- Verifica que el préstamo nuevo y la actualización de libros_disponibles quedaron guardados:
SELECT id_prestamo, id_usuario, fecha_prestamo, fecha_limite, estado FROM prestamos ORDER BY id_prestamo;
SELECT id_libro, titulo, cantidad_libros, libros_disponibles FROM libros WHERE id_libro = 2;

-- ------------------------------------------------------------
-- 9. Ejemplo de reversión con ROLLBACK:
-- Simular un cambio y cancelarlo antes de confirmar
-- ------------------------------------------------------------
BEGIN;

UPDATE usuarios
SET estado = 'SUSPENDIDO'
WHERE id_usuario = 1;

-- Revisa temporalmente dentro de la transacción:
SELECT id_usuario, nombre, estado FROM usuarios WHERE id_usuario = 1;

-- Deshace el cambio:
ROLLBACK;

-- Confirma que Ana Sofía sigue ACTIVA:
SELECT id_usuario, nombre, estado FROM usuarios WHERE id_usuario = 1;