package com.sistemaventasweb.dto.response;

import java.math.BigDecimal;

import com.sistemaventasweb.model.DetalleVenta;

/**
 * JSON de detalle de venta: { idDetalleVenta, producto, cantidad, precioUnidad,
 * importeTotal } — contrato exacto con DetalleVenta en models.ts.
 */
public record DetalleVentaResponse(Long idDetalleVenta, ProductoResponse producto, Integer cantidad,
		BigDecimal precioUnidad, BigDecimal importeTotal) {

	public static DetalleVentaResponse from(DetalleVenta detalle) {
		return new DetalleVentaResponse(detalle.getIdDetalleVenta(),
				detalle.getProducto() != null ? ProductoResponse.from(detalle.getProducto()) : null,
				detalle.getCantidad(), detalle.getPrecioUnidad(), detalle.getImporteTotal());
	}
}
