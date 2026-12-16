package com.sistemaventasweb.dto.response;

import java.math.BigDecimal;

import com.sistemaventasweb.model.Producto;

/**
 * JSON de producto: { idProducto, codigo, nombre, descripcion, precioCompra,
 * precio, stock, stockMinimo, categoria, activo } — contrato exacto con
 * Producto en frontend/src/app/core/models.ts.
 */
public record ProductoResponse(Long idProducto, String codigo, String nombre, String descripcion,
		BigDecimal precioCompra, BigDecimal precio, Integer stock, Integer stockMinimo,
		CategoriaResponse categoria, Boolean activo) {

	public static ProductoResponse from(Producto producto) {
		return new ProductoResponse(producto.getIdProducto(), producto.getCodigo(), producto.getNombre(),
				producto.getDescripcion(), producto.getPrecioCompra(), producto.getPrecio(), producto.getStock(),
				producto.getStockMinimo(),
				producto.getCategoria() != null ? CategoriaResponse.from(producto.getCategoria()) : null,
				producto.getActivo());
	}
}
