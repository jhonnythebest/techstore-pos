package com.sistemaventasweb.controller.api;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sistemaventasweb.dto.ProductoRequest;
import com.sistemaventasweb.dto.response.ProductoResponse;
import com.sistemaventasweb.service.IProductoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/*
 * ProductoRestController (S4/S5/S7) — delega exclusivamente en IProductoService
 * y responde ProductoResponse (nunca la entidad). GET /api/productos se
 * mantiene para Angular; GET /api/productos/page agrega paginacion con
 * Pageable (?page=&size=&sort=).
 */
@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoRestController {

	private final IProductoService productoService;

	@GetMapping
	public List<ProductoResponse> listar() {
		return productoService.listar();
	}

	@GetMapping("/page")
	public Page<ProductoResponse> listarPaginado(Pageable pageable, @RequestParam(required = false) String q) {
		return productoService.listarPaginado(pageable, q);
	}

	@GetMapping("/{id}")
	public ProductoResponse obtener(@PathVariable Long id) {
		return productoService.obtenerPorId(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ProductoResponse crear(@Valid @RequestBody ProductoRequest request) {
		return productoService.crear(request);
	}

	@PutMapping("/{id}")
	public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest request) {
		return productoService.actualizar(id, request);
	}

	/** Eliminacion logica (activo = false), igual que en el sistema original. */
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void eliminar(@PathVariable Long id) {
		productoService.eliminar(id);
	}
}
