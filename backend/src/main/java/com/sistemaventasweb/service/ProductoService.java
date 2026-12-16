package com.sistemaventasweb.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistemaventasweb.dto.ProductoRequest;
import com.sistemaventasweb.dto.response.ProductoResponse;
import com.sistemaventasweb.exception.BadRequestException;
import com.sistemaventasweb.exception.BusinessConflictException;
import com.sistemaventasweb.exception.ResourceNotFoundException;
import com.sistemaventasweb.model.Categoria;
import com.sistemaventasweb.model.Producto;
import com.sistemaventasweb.repository.CategoriaRepository;
import com.sistemaventasweb.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;

/*
 * ProductoService (S4) — logica de negocio de productos. Implementa
 * IProductoService y expone el listado paginado del endpoint
 * GET /api/productos/page (S7).
 */
@Service
@RequiredArgsConstructor
public class ProductoService implements IProductoService {

	private final ProductoRepository productoRepository;
	private final CategoriaRepository categoriaRepository;

	@Override
	@Transactional(readOnly = true)
	public List<ProductoResponse> listar() {
		return productoRepository.findByActivoTrue().stream().map(ProductoResponse::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public Page<ProductoResponse> listarPaginado(Pageable pageable, String q) {
		Page<Producto> page = (q == null || q.isBlank())
				? productoRepository.findByActivoTrue(pageable)
				: productoRepository.buscarActivos(q.trim(), pageable);
		return page.map(ProductoResponse::from);
	}

	@Override
	@Transactional(readOnly = true)
	public ProductoResponse obtenerPorId(Long id) {
		return ProductoResponse.from(buscarActivo(id));
	}

	@Override
	@Transactional
	public ProductoResponse crear(ProductoRequest request) {
		String codigo = request.codigo().trim();
		if (productoRepository.existsByCodigo(codigo)) {
			throw new BusinessConflictException("Ya existe un producto con ese código");
		}
		Producto producto = Producto.builder().codigo(codigo).build();
		copiarDatos(producto, request);
		return ProductoResponse.from(productoRepository.save(producto));
	}

	@Override
	@Transactional
	public ProductoResponse actualizar(Long id, ProductoRequest request) {
		Producto producto = buscarActivo(id);
		String codigo = request.codigo().trim();
		if (productoRepository.existsByCodigoAndIdProductoNot(codigo, id)) {
			throw new BusinessConflictException("Ya existe un producto con ese código");
		}
		producto.setCodigo(codigo);
		copiarDatos(producto, request);
		return ProductoResponse.from(productoRepository.save(producto));
	}

	/** Eliminacion logica (activo = false), igual que en el sistema original. */
	@Override
	@Transactional
	public void eliminar(Long id) {
		Producto producto = buscarActivo(id);
		producto.setActivo(false);
		productoRepository.save(producto);
	}

	private void copiarDatos(Producto producto, ProductoRequest request) {
		Categoria categoria = categoriaRepository.findById(request.idCategoria())
				.filter(c -> !Boolean.FALSE.equals(c.getActivo()))
				.orElseThrow(() -> new BadRequestException("La categoría no existe"));
		producto.setNombre(request.nombre().trim());
		producto.setDescripcion(request.descripcion());
		producto.setPrecioCompra(request.precioCompra());
		producto.setPrecio(request.precio());
		producto.setStock(request.stock());
		producto.setStockMinimo(request.stockMinimo());
		producto.setCategoria(categoria);
	}

	private Producto buscarActivo(Long id) {
		return productoRepository.findById(id).filter(p -> !Boolean.FALSE.equals(p.getActivo()))
				.orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));
	}
}
