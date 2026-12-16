-- =====================================================================
-- V1__baseline.sql
-- Esquema base de TechStore (MySQL 8+).
-- Estructura equivalente al dump original db_techstore.sql.
-- Los datos de demostracion NO viven aqui: ver db/seed/R__seed_demo_data.sql
-- (solo se aplica cuando FLYWAY_LOCATIONS incluye classpath:db/seed).
-- =====================================================================

CREATE TABLE rol (
    id_rol bigint NOT NULL AUTO_INCREMENT,
    activo tinyint(1) DEFAULT '1',
    descripcion varchar(60) DEFAULT NULL,
    fecha_registro datetime(6) DEFAULT NULL,
    PRIMARY KEY (id_rol)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE usuario (
    id_usuario bigint NOT NULL AUTO_INCREMENT,
    activo tinyint(1) DEFAULT '1',
    apellidos varchar(60) DEFAULT NULL,
    clave varchar(100) DEFAULT NULL,
    correo varchar(60) DEFAULT NULL,
    fecha_registro datetime(6) DEFAULT NULL,
    nombres varchar(60) DEFAULT NULL,
    id_rol bigint DEFAULT NULL,
    PRIMARY KEY (id_usuario),
    KEY idx_usuario_rol (id_rol),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol (id_rol)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE categoria (
    id_categoria bigint NOT NULL AUTO_INCREMENT,
    activo tinyint(1) DEFAULT '1',
    descripcion varchar(100) DEFAULT NULL,
    fecha_registro datetime(6) DEFAULT NULL,
    PRIMARY KEY (id_categoria)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE cliente (
    id_cliente bigint NOT NULL AUTO_INCREMENT,
    activo tinyint(1) DEFAULT '1',
    direccion varchar(100) DEFAULT NULL,
    email varchar(100) DEFAULT NULL,
    fecha_registro datetime(6) DEFAULT NULL,
    nombre varchar(100) DEFAULT NULL,
    numero_documento varchar(50) DEFAULT NULL,
    telefono varchar(50) DEFAULT NULL,
    tipo_documento varchar(50) DEFAULT NULL,
    PRIMARY KEY (id_cliente)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE metodo_pago (
    id_metodo_pago bigint NOT NULL AUTO_INCREMENT,
    activo tinyint(1) DEFAULT '1',
    descripcion varchar(50) DEFAULT NULL,
    fecha_registro datetime(6) DEFAULT NULL,
    PRIMARY KEY (id_metodo_pago)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE comprobante_numero (
    id bigint NOT NULL AUTO_INCREMENT,
    serie varchar(10) DEFAULT NULL,
    tipo_documento varchar(20) DEFAULT NULL,
    ultimo_numero bigint DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_comprobante_tipo_documento (tipo_documento)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE producto (
    id_producto bigint NOT NULL AUTO_INCREMENT,
    activo tinyint(1) DEFAULT '1',
    codigo varchar(100) DEFAULT NULL,
    descripcion varchar(200) DEFAULT NULL,
    fecha_registro datetime(6) DEFAULT NULL,
    nombre varchar(100) DEFAULT NULL,
    precio decimal(18,2) DEFAULT NULL,
    precio_compra decimal(18,2) DEFAULT NULL,
    stock int DEFAULT NULL,
    stock_minimo int DEFAULT NULL,
    version bigint DEFAULT NULL,
    id_categoria bigint DEFAULT NULL,
    PRIMARY KEY (id_producto),
    KEY idx_producto_categoria (id_categoria),
    CONSTRAINT fk_producto_categoria FOREIGN KEY (id_categoria) REFERENCES categoria (id_categoria)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE venta (
    id_venta bigint NOT NULL AUTO_INCREMENT,
    activo tinyint(1) DEFAULT '1',
    fecha_registro datetime(6) DEFAULT NULL,
    igv decimal(18,2) DEFAULT NULL,
    importe_cambio decimal(18,2) DEFAULT NULL,
    importe_recibido decimal(18,2) DEFAULT NULL,
    numero bigint DEFAULT NULL,
    serie varchar(10) DEFAULT NULL,
    subtotal decimal(18,2) DEFAULT NULL,
    tipo_documento varchar(50) DEFAULT NULL,
    total decimal(18,2) DEFAULT NULL,
    id_cliente bigint DEFAULT NULL,
    id_metodo_pago bigint DEFAULT NULL,
    id_usuario bigint DEFAULT NULL,
    PRIMARY KEY (id_venta),
    KEY idx_venta_cliente (id_cliente),
    KEY idx_venta_metodo_pago (id_metodo_pago),
    KEY idx_venta_usuario (id_usuario),
    CONSTRAINT fk_venta_cliente FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente),
    CONSTRAINT fk_venta_metodo_pago FOREIGN KEY (id_metodo_pago) REFERENCES metodo_pago (id_metodo_pago),
    CONSTRAINT fk_venta_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE detalle_venta (
    id_detalle_venta bigint NOT NULL AUTO_INCREMENT,
    activo tinyint(1) DEFAULT '1',
    cantidad int DEFAULT NULL,
    fecha_registro datetime(6) DEFAULT NULL,
    importe_total decimal(18,2) DEFAULT NULL,
    precio_unidad decimal(18,2) DEFAULT NULL,
    id_producto bigint DEFAULT NULL,
    id_venta bigint DEFAULT NULL,
    PRIMARY KEY (id_detalle_venta),
    KEY idx_detalle_venta_producto (id_producto),
    KEY idx_detalle_venta_venta (id_venta),
    CONSTRAINT fk_detalle_venta_venta FOREIGN KEY (id_venta) REFERENCES venta (id_venta),
    CONSTRAINT fk_detalle_venta_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE cierre_caja (
    id_cierre bigint NOT NULL AUTO_INCREMENT,
    diferencia decimal(18,2) DEFAULT NULL,
    estado varchar(20) DEFAULT NULL,
    fecha_apertura datetime(6) DEFAULT NULL,
    fecha_cierre datetime(6) DEFAULT NULL,
    fecha_registro datetime(6) DEFAULT NULL,
    monto_apertura decimal(18,2) DEFAULT NULL,
    monto_esperado decimal(18,2) DEFAULT NULL,
    monto_real decimal(18,2) DEFAULT NULL,
    observaciones varchar(300) DEFAULT NULL,
    total_ventas int DEFAULT NULL,
    id_usuario bigint DEFAULT NULL,
    PRIMARY KEY (id_cierre),
    KEY idx_cierre_caja_usuario (id_usuario),
    CONSTRAINT fk_cierre_caja_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE detalle_cierre_caja (
    id_detalle_cierre bigint NOT NULL AUTO_INCREMENT,
    cantidad_ventas int DEFAULT NULL,
    fecha_registro datetime(6) DEFAULT NULL,
    monto_esperado decimal(18,2) DEFAULT NULL,
    monto_real decimal(18,2) DEFAULT NULL,
    id_cierre bigint DEFAULT NULL,
    id_metodo_pago bigint DEFAULT NULL,
    PRIMARY KEY (id_detalle_cierre),
    KEY idx_detalle_cierre_cierre (id_cierre),
    KEY idx_detalle_cierre_metodo_pago (id_metodo_pago),
    CONSTRAINT fk_detalle_cierre_metodo_pago FOREIGN KEY (id_metodo_pago) REFERENCES metodo_pago (id_metodo_pago),
    CONSTRAINT fk_detalle_cierre_cierre FOREIGN KEY (id_cierre) REFERENCES cierre_caja (id_cierre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
