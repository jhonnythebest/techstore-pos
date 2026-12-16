package com.sistemaventasweb.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.sistemaventasweb.dto.ProductoRequest;
import com.sistemaventasweb.dto.response.ProductoResponse;

/**
 * IProductoService (S4) — logica de negocio de productos.
 */
public interface IProductoService {

	List<ProductoResponse> listar();

	/** Endpoint paginado GET /api/productos/page (S7): paginacion + busqueda opcional por q. */
	Page<ProductoResponse> listarPaginado(Pageable pageable, String q);

	ProductoResponse obtenerPorId(Long id);

	ProductoResponse crear(ProductoRequest request);

	ProductoResponse actualizar(Long id, ProductoRequest request);

	/** Eliminacion logica (activo = false). */
	void eliminar(Long id);
}
