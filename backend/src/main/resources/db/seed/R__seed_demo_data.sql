-- =====================================================================
-- R__seed_demo_data.sql
-- Datos de demostracion (mismos registros que el dump original db_techstore.sql).
-- Ubicacion: db/seed -> solo se aplica si FLYWAY_LOCATIONS incluye classpath:db/seed.
-- Idempotente: INSERT IGNORE con claves primarias explicitas.
-- Usuarios semilla: admin@techstore.com / Admin123  y  vendedor@techstore.com / Vendedor123
-- =====================================================================

INSERT IGNORE INTO rol (id_rol, activo, descripcion, fecha_registro) VALUES
(1, 1, 'ADMINISTRADOR', '2026-06-15 23:14:11.000000'),
(2, 1, 'VENDEDOR', '2026-06-15 23:14:11.000000');

INSERT IGNORE INTO usuario (id_usuario, activo, apellidos, clave, correo, fecha_registro, nombres, id_rol) VALUES
(1, 1, 'Sistema', '$2a$10$Q795D975cG79JIO6VzFsduJow6nz0C30ZL4NSMw9gg5ugaNJlbN3m', 'admin@techstore.com', '2026-06-15 23:18:31.000000', 'Administrador', 1),
(2, 1, 'Ventas', '$2a$10$XB7zBtxbE.GRqLmqeaRUxeKt.mXoITcE7DC9flVE1g30E/WwH61SW', 'vendedor@techstore.com', '2026-06-15 23:20:00.000000', 'Vendedor', 2);

INSERT IGNORE INTO categoria (id_categoria, activo, descripcion, fecha_registro) VALUES
(2, 1, 'Laptops Gaming', '2026-06-22 22:31:22.872337'),
(4, 1, 'Monitores', '2026-06-20 07:44:34.311572'),
(8, 1, 'Teclados', '2026-06-20 08:59:21.063899'),
(10, 1, 'PC Escritorio', '2026-06-20 09:33:48.339879'),
(16, 1, 'Periféricos', '2026-06-21 06:58:20.029348');

INSERT IGNORE INTO cliente (id_cliente, activo, direccion, email, fecha_registro, nombre, numero_documento, telefono, tipo_documento) VALUES
(1, 1, 'Av. Mariano Lino Urquieta 245, Ilo', 'juan.perez@gmail.com', '2026-06-22 22:31:52.525885', 'Juan Carlos Pérez Quispe', '74859631', '987654321', 'DNI'),
(2, 0, 'Jr. Casuarinas s/n ', 'juanr@gmail.com', '2026-06-21 21:20:03.719032', 'Juan Romero Ascarza', '12345678', '987654321', 'DNI'),
(3, 1, 'Calle Ayacucho 320, Arequipa', 'maria.lopez@gmail.com', '2026-06-21 21:25:29.797375', 'María López Torres', '46278195', '963258742', 'DNI'),
(4, 1, 'Av. Ejército 1450, Arequipa', 'contacto@comercialandina.pe', '2026-06-21 21:26:34.116234', 'Comercial Andina SAC', '20598765432', '954321678', 'RUC'),
(5, 0, 'Urb. La Merced Mz B Lt 8', 'diego.rv@gmail.com', '2026-06-21 21:27:30.764560', 'Diego Ramos Vargas', '71458963', '998741236', 'DNI'),
(6, 1, 'Parque Industrial K-12', 'admin@invdigital.pe', '2026-06-21 21:28:33.238834', 'Inversiones Digitales EIRL', '20456789123', '987123654', 'RUC');

INSERT IGNORE INTO metodo_pago (id_metodo_pago, activo, descripcion, fecha_registro) VALUES
(1, 1, 'Efectivo', '2026-06-21 23:39:51.000000'),
(2, 1, 'Tarjeta', '2026-06-21 23:39:51.000000'),
(3, 1, 'Yape', '2026-06-21 23:39:51.000000'),
(4, 1, 'Plin', '2026-06-21 23:39:51.000000'),
(5, 1, 'Transferencia', '2026-06-21 23:39:51.000000');

INSERT IGNORE INTO comprobante_numero (id, serie, tipo_documento, ultimo_numero) VALUES
(1, 'B001', 'BOLETA', 2),
(2, 'F001', 'FACTURA', 3);

INSERT IGNORE INTO producto (id_producto, activo, codigo, descripcion, fecha_registro, nombre, precio, precio_compra, stock, stock_minimo, version, id_categoria) VALUES
(1, 1, 'LAP001', 'Laptop Lenovo IdeaPad 3', '2026-06-21 06:57:26.944531', 'Laptop Lenovo IdeaPad 3', 3500.00, 2800.00, 7, 2, 3, 2),
(2, 1, 'MOU001', 'Mouse gamer RGB 8000 DPI', '2026-06-21 06:59:46.654187', 'Mouse Logitech G203', 135.90, 80.00, 8, 3, 4, 16),
(3, 1, 'MON001', 'Monitor Full HD IPS 75Hz', '2026-06-21 07:08:17.960801', 'Monitor LG 24"', 600.00, 420.00, 4, 1, 3, 4),
(4, 1, 'TECL001', 'Teclado gaming', '2026-06-22 22:34:00.255288', 'Teclado', 100.00, 70.00, 9, 3, 4, 8),
(5, 1, 'AUD001', 'Auriculares inalámbricos de diadema con cancelación de ruido', '2026-06-23 11:49:10.716055', 'Auriculares Sony WH-1000XM4', 1150.00, 800.00, 10, 2, 0, 16);

INSERT IGNORE INTO venta (id_venta, activo, fecha_registro, igv, importe_cambio, importe_recibido, numero, serie, subtotal, tipo_documento, total, id_cliente, id_metodo_pago, id_usuario) VALUES
(1, 1, '2026-06-22 09:55:14.225219', 625.42, 0.00, 4100.00, 1, 'F001', 3474.58, 'FACTURA', 4100.00, 4, 3, 1),
(2, 1, '2026-06-22 10:03:16.764803', 41.46, 28.20, 300.00, 1, 'B001', 230.34, 'BOLETA', 271.80, 1, 1, 1),
(3, 1, '2026-06-22 22:36:29.365067', 106.78, 50.00, 750.00, 2, 'B001', 593.22, 'BOLETA', 700.00, 3, 1, 1),
(4, 1, '2026-06-22 22:50:38.438770', 35.98, 0.00, 235.90, 2, 'F001', 199.92, 'FACTURA', 235.90, 6, 3, 1),
(5, 1, '2026-06-23 00:18:16.692496', 35.98, 0.00, 235.90, 3, 'F001', 199.92, 'FACTURA', 235.90, 6, 4, 1);

INSERT IGNORE INTO detalle_venta (id_detalle_venta, activo, cantidad, fecha_registro, importe_total, precio_unidad, id_producto, id_venta) VALUES
(1, 1, 1, '2026-06-22 09:55:14.355054', 600.00, 600.00, 3, 1),
(2, 1, 1, '2026-06-22 09:55:14.571069', 3500.00, 3500.00, 1, 1),
(3, 1, 2, '2026-06-22 10:03:16.768787', 271.80, 135.90, 2, 2),
(4, 1, 1, '2026-06-22 22:36:29.376056', 100.00, 100.00, 4, 3),
(5, 1, 1, '2026-06-22 22:36:29.391971', 600.00, 600.00, 3, 3),
(6, 1, 1, '2026-06-22 22:50:38.442760', 100.00, 100.00, 4, 4),
(7, 1, 1, '2026-06-22 22:50:38.457720', 135.90, 135.90, 2, 4),
(8, 1, 1, '2026-06-23 00:18:16.734514', 135.90, 135.90, 2, 5),
(9, 1, 1, '2026-06-23 00:18:17.104289', 100.00, 100.00, 4, 5);
