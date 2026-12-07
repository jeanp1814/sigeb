-- Ejecutar una sola vez sobre una base de pruebas recién creada.
START TRANSACTION;

INSERT INTO usuarios (id_usuario, rol, documento, nombres, apellidos, correo, activo, codigo)
VALUES (12, 'LECTOR', '00000012', 'Lucía', 'Rojas', 'lucia@example.test', 1, 'LEC-12'),
       (32, 'ADMINISTRADOR', '00000032', 'Ana', 'Paredes', 'ana@example.test', 1, 'ADM-32');

INSERT INTO categorias VALUES (71, 'Literatura', 'Narrativa latinoamericana');
INSERT INTO autores VALUES (17, 'Gabriel García Márquez');
INSERT INTO libros (id_libro, isbn, titulo, editorial, `año_publicacion`, id_categoria)
VALUES (61, 'ISBN-DEMO-001', 'Crónica de una muerte anunciada', 'Editorial de prueba', 1981, 71);
INSERT INTO libro_autor VALUES (61, 17, 1);
INSERT INTO ejemplares (id_ejemplar, id_libro, codigo_inventario, ubicacion, estado)
VALUES (91, 61, 'LIB-001', 'Área 32', 'Disponible'),
       (92, 61, 'LIB-002', 'Área 33', 'Prestado');
INSERT INTO prestamos (id_prestamo, fecha_prestamo, id_lector, id_admin_registro)
VALUES (80, '2026-11-17', 12, 32);
INSERT INTO detalles_prestamo (
    id_detalle, id_prestamo, id_ejemplar, fecha_limite, fecha_devolucion, id_admin_devolucion, observacion
)
VALUES (200, 80, 91, '2026-11-24', '2026-11-26', 32, 'Devolución registrada'),
       (201, 80, 92, '2026-11-24', NULL, NULL, '');
INSERT INTO penalizaciones VALUES (1, 200, 'Devolución tardía', 2, '3.00', 0);

COMMIT;
