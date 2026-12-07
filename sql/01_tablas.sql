-- Seleccionar la base sigeb antes de ejecutar. Ejecutar una sola vez.
CREATE TABLE usuarios (
    id_usuario INT PRIMARY KEY,
    rol VARCHAR(20) NOT NULL,
    documento VARCHAR(30) NOT NULL UNIQUE,
    nombres VARCHAR(120) NOT NULL,
    apellidos VARCHAR(120) NOT NULL,
    correo VARCHAR(180) NOT NULL,
    activo INT NOT NULL,
    codigo VARCHAR(80) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE politica_prestamo (
    id_politica INT PRIMARY KEY,
    dias_prestamo INT NOT NULL,
    maximo_ejemplares_activos INT NOT NULL,
    penalizacion_por_dia DECIMAL(16,2) NOT NULL,
    bloquear_por_penalizacion INT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE autores (
    id_autor INT PRIMARY KEY,
    nombre_completo VARCHAR(180) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE categorias (
    id_categoria INT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    descripcion TEXT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE libros (
    id_libro INT PRIMARY KEY,
    isbn VARCHAR(40) NOT NULL UNIQUE,
    titulo VARCHAR(240) NOT NULL,
    editorial VARCHAR(180) NOT NULL,
    `año_publicacion` INT NOT NULL,
    id_categoria INT NOT NULL,
    FOREIGN KEY (id_categoria) REFERENCES categorias(id_categoria)
) ENGINE=InnoDB;

CREATE TABLE libro_autor (
    id_libro INT NOT NULL,
    id_autor INT NOT NULL,
    orden INT NOT NULL,
    PRIMARY KEY (id_libro, id_autor),
    UNIQUE (id_libro, orden),
    FOREIGN KEY (id_libro) REFERENCES libros(id_libro),
    FOREIGN KEY (id_autor) REFERENCES autores(id_autor)
) ENGINE=InnoDB;

CREATE TABLE ejemplares (
    id_ejemplar INT PRIMARY KEY,
    id_libro INT NOT NULL,
    codigo_inventario VARCHAR(80) NOT NULL UNIQUE,
    ubicacion VARCHAR(180) NOT NULL,
    estado VARCHAR(25) NOT NULL,
    FOREIGN KEY (id_libro) REFERENCES libros(id_libro)
) ENGINE=InnoDB;

CREATE TABLE prestamos (
    id_prestamo INT AUTO_INCREMENT PRIMARY KEY,
    fecha_prestamo DATE NOT NULL,
    id_lector INT NOT NULL,
    id_admin_registro INT NOT NULL,
    FOREIGN KEY (id_lector) REFERENCES usuarios(id_usuario),
    FOREIGN KEY (id_admin_registro) REFERENCES usuarios(id_usuario)
) ENGINE=InnoDB;

CREATE TABLE detalles_prestamo (
    id_detalle INT AUTO_INCREMENT PRIMARY KEY,
    id_prestamo INT NOT NULL,
    id_ejemplar INT NOT NULL,
    fecha_limite DATE NOT NULL,
    fecha_devolucion DATE,
    id_admin_devolucion INT,
    observacion VARCHAR(4000) NOT NULL,
    FOREIGN KEY (id_prestamo) REFERENCES prestamos(id_prestamo),
    FOREIGN KEY (id_ejemplar) REFERENCES ejemplares(id_ejemplar),
    FOREIGN KEY (id_admin_devolucion) REFERENCES usuarios(id_usuario),
    UNIQUE (id_prestamo, id_ejemplar)
) ENGINE=InnoDB;

CREATE TABLE penalizaciones (
    id_penalizacion INT AUTO_INCREMENT PRIMARY KEY,
    id_detalle INT NOT NULL UNIQUE,
    motivo VARCHAR(250) NOT NULL,
    dias_retraso INT NOT NULL,
    monto DECIMAL(16,2) NOT NULL,
    resuelta INT NOT NULL DEFAULT 0,
    FOREIGN KEY (id_detalle) REFERENCES detalles_prestamo(id_detalle)
) ENGINE=InnoDB;

CREATE TABLE sigeb_migracion (
    id INT PRIMARY KEY,
    completada INT NOT NULL
) ENGINE=InnoDB;

START TRANSACTION;
INSERT INTO politica_prestamo VALUES (1, 7, 3, 1.50, 1);
INSERT INTO sigeb_migracion VALUES (1, 0);
COMMIT;
