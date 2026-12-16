package com.sistemaventasweb.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistemaventasweb.dto.CategoriaRequest;
import com.sistemaventasweb.dto.response.CategoriaResponse;
import com.sistemaventasweb.exception.BusinessConflictException;
import com.sistemaventasweb.exception.ResourceNotFoundException;
import com.sistemaventasweb.model.Categoria;
import com.sistemaventasweb.model.Producto;
import com.sistemaventasweb.repository.CategoriaRepository;
import com.sistemaventasweb.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;

/*
 * CategoriaService (S4) — logica de negocio de categorias. Implementa
 * ICategoriaService; los errores se comunican con excepciones tipadas que
 * ApiExceptionHandler convierte en JSON 4xx/5xx.
 */
@Service
@RequiredArgsConstructor
public class CategoriaService implements ICategoriaService {

	private final CategoriaRepository categoriaRepository;
	private final ProductoRepository productoRepository;

	@Override
	@Transactional(readOnly = true)
	public List<CategoriaResponse> listar() {
		return categoriaRepository.findByActivoTrue().stream().map(CategoriaResponse::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public CategoriaResponse obtenerPorId(Long id) {
		return CategoriaResponse.from(buscarActivo(id));
	}

	@Override
	@Transactional
	public CategoriaResponse crear(CategoriaRequest request) {
		String descripcion = request.descripcion().trim();
		if (categoriaRepository.existsByDescripcionIgnoreCaseAndActivoTrue(descripcion)) {
			throw new BusinessConflictException("Ya existe una categoría con esa descripción");
		}
		Categoria categoria = categoriaRepository.save(Categoria.builder().descripcion(descripcion).build());
		return CategoriaResponse.from(categoria);
	}

	@Override
	@Transactional
	public CategoriaResponse actualizar(Long id, CategoriaRequest request) {
		Categoria categoria = buscarActivo(id);
		String descripcion = request.descripcion().trim();
		if (categoriaRepository.existsByDescripcionIgnoreCaseAndActivoTrueAndIdCategoriaNot(descripcion, id)) {
			throw new BusinessConflictException("Ya existe una categoría con esa descripción");
		}
		categoria.setDescripcion(descripcion);
		return CategoriaResponse.from(categoriaRepository.save(categoria));
	}

	/** Eliminacion logica (activo = false), igual que en el sistema original. */
	@Override
	@Transactional
	public void eliminar(Long id) {
		Categoria categoria = buscarActivo(id);
		boolean tieneProductos = productoRepository.findByCategoriaIdCategoria(id).stream()
				.anyMatch(p -> !Boolean.FALSE.equals(p.getActivo()));
		if (tieneProductos) {
			throw new BusinessConflictException("No se puede eliminar: la categoría tiene productos activos");
		}
		categoria.setActivo(false);
		categoriaRepository.save(categoria);
	}

	private Categoria buscarActivo(Long id) {
		return categoriaRepository.findById(id).filter(c -> Boolean.TRUE.equals(c.getActivo()))
				.orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));
	}
}
