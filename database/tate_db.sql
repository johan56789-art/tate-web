CREATE TABLE IF NOT EXISTS usuarios (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    email VARCHAR(120) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    rol VARCHAR(20) NOT NULL CHECK (rol IN ('ADMIN', 'EMPLEADO', 'CLIENTE')),
    bloqueado BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS items_tate (
    id SERIAL PRIMARY KEY,
    titulo VARCHAR(140) NOT NULL,
    sede VARCHAR(80) NOT NULL,
    tipo VARCHAR(30) NOT NULL,
    precio NUMERIC(10, 2) NOT NULL CHECK (precio >= 0),
    cupo INT NOT NULL CHECK (cupo >= 0)
);

CREATE TABLE IF NOT EXISTS transacciones (
    id SERIAL PRIMARY KEY,
    usuario_id INT NOT NULL REFERENCES usuarios(id),
    item_id INT NOT NULL REFERENCES items_tate(id),
    cantidad INT NOT NULL CHECK (cantidad > 0),
    total NUMERIC(10, 2) NOT NULL CHECK (total >= 0),
    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    fecha_compra TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS bitacora (
    id SERIAL PRIMARY KEY,
    usuario_id INT REFERENCES usuarios(id),
    accion VARCHAR(80) NOT NULL,
    detalle VARCHAR(255) NOT NULL,
    ip_cliente VARCHAR(60) NOT NULL,
    fecha_hora TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO usuarios (nombre, email, password, rol, bloqueado) VALUES
('Admin Tate', 'admin@tate.org.uk', 'Admin1234', 'ADMIN', FALSE),
('Empleado Tate', 'empleado@tate.org.uk', 'Emple1234', 'EMPLEADO', FALSE),
('Cliente Tate', 'cliente@tate.org.uk', 'Clien1234', 'CLIENTE', FALSE)
ON CONFLICT (email) DO NOTHING;

INSERT INTO items_tate (titulo, sede, tipo, precio, cupo) VALUES
('Yayoi Kusama: Infinity Mirrors', 'Tate Modern', 'EXPOSICION', 24.00, 50),
('J.M.W. Turner: Light and Colour', 'Tate Britain', 'EXPOSICION', 18.00, 80),
('Tate Modern Tote Bag', 'Tate Modern', 'TIENDA', 15.00, 120);