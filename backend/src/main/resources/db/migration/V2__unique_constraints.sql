-- =====================================================================
-- V2__unique_constraints.sql
-- Indices unicos que las entidades ya declaran con unique = true y que el
-- dump original / V1 no creaban: cliente.numero_documento y producto.codigo.
-- (comprobante_numero.tipo_documento ya tiene su UNIQUE en V1.)
-- Los servicios validan duplicados en codigo (existsBy...); estos indices
-- ademas los garantizan a nivel de base de datos.
-- =====================================================================

ALTER TABLE cliente ADD CONSTRAINT uk_cliente_numero_documento UNIQUE (numero_documento);
ALTER TABLE producto ADD CONSTRAINT uk_producto_codigo UNIQUE (codigo);
