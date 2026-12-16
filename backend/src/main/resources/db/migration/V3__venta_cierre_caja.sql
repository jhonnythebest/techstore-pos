-- =====================================================================
-- V3__venta_cierre_caja.sql
-- Vincula cada venta con el turno de caja que la origino (Fase 1).
-- La columna es nullable para conservar las ventas historicas previas
-- a la regla "no se vende sin caja abierta"; toda venta nueva se
-- persiste con id_cierre.
-- =====================================================================

ALTER TABLE venta ADD COLUMN id_cierre bigint NULL;
ALTER TABLE venta ADD CONSTRAINT fk_venta_cierre FOREIGN KEY (id_cierre) REFERENCES cierre_caja (id_cierre);
CREATE INDEX idx_venta_cierre ON venta (id_cierre);
