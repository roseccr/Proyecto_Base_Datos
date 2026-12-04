DROP TABLE IF EXISTS multas CASCADE;
DROP TABLE IF EXISTS detalle_prestamo CASCADE;
DROP TABLE IF EXISTS prestamos CASCADE;
DROP TABLE IF EXISTS libros CASCADE;
DROP TABLE IF EXISTS usuarios CASCADE;
DROP TABLE IF EXISTS categorias CASCADE;

-- 1. Categorías
CREATE TABLE categorias (
    id_categoria SERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    descripcion TEXT
);

-- 2. Usuarios
CREATE TABLE usuarios (
    id_usuario SERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    correo VARCHAR(120) NOT NULL UNIQUE,
    tipo_usuario VARCHAR(20) NOT NULL DEFAULT 'ESTUDIANTE'
        CONSTRAINT chk_usuario_tipo CHECK (tipo_usuario IN ('ESTUDIANTE', 'DOCENTE', 'EXTERNO')),
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO'
        CONSTRAINT chk_usuario_estado CHECK (estado IN ('ACTIVO', 'SUSPENDIDO'))
);

-- 3. Libros
CREATE TABLE libros (
    id_libro SERIAL PRIMARY KEY,
    isbn VARCHAR(20) NOT NULL UNIQUE,
    titulo VARCHAR(150) NOT NULL,
    autor VARCHAR(120) NOT NULL,
    anio_publicacion INT,
    id_categoria INT NOT NULL,
    cantidad_libros INT NOT NULL
        CONSTRAINT chk_libros_cantidad_total CHECK (cantidad_libros >= 0),
    libros_disponibles INT NOT NULL
        CONSTRAINT chk_libros_disponibles CHECK (
            libros_disponibles >= 0 AND libros_disponibles <= cantidad_libros
        ),
    CONSTRAINT fk_libros_categoria FOREIGN KEY (id_categoria)
        REFERENCES categorias (id_categoria)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);

-- 4. Préstamos
CREATE TABLE prestamos (
    id_prestamo SERIAL PRIMARY KEY,
    id_usuario INT NOT NULL,
    fecha_prestamo DATE NOT NULL DEFAULT CURRENT_DATE,
    fecha_limite DATE NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO'
        CONSTRAINT chk_prestamo_estado CHECK (estado IN ('ACTIVO', 'DEVUELTO', 'VENCIDO')),
    CONSTRAINT chk_prestamo_fechas CHECK (fecha_limite >= fecha_prestamo),
    CONSTRAINT fk_prestamos_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios (id_usuario)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);

-- 5. Detalle de Préstamo 
CREATE TABLE detalle_prestamo (
    id_detalle SERIAL PRIMARY KEY,
    id_prestamo INT NOT NULL,
    id_libro INT NOT NULL,
    fecha_devolucion_real DATE,
    estado_devolucion VARCHAR(20)
        CONSTRAINT chk_detalle_estado_devolucion CHECK (
            estado_devolucion IS NULL OR estado_devolucion IN ('BUENO', 'PERDIDO')
        ),
    CONSTRAINT fk_detalle_prestamo FOREIGN KEY (id_prestamo)
        REFERENCES prestamos (id_prestamo)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_detalle_libro FOREIGN KEY (id_libro)
        REFERENCES libros (id_libro)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);

-- 6. Multas
CREATE TABLE multas (
    id_multa SERIAL PRIMARY KEY,
    id_prestamo INT NOT NULL,
    monto NUMERIC(8,2) NOT NULL
        CONSTRAINT chk_multa_monto CHECK (monto > 0),
    motivo VARCHAR(25) NOT NULL
        CONSTRAINT chk_multa_motivo CHECK (motivo IN ('RETRASO', 'LIBRO_DANADO', 'LIBRO_PERDIDO')),
    estado_pago VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE'
        CONSTRAINT chk_multa_estado_pago CHECK (estado_pago IN ('PENDIENTE', 'PAGADA', 'CONDONADA')),
    CONSTRAINT fk_multas_prestamo FOREIGN KEY (id_prestamo)
        REFERENCES prestamos (id_prestamo)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);