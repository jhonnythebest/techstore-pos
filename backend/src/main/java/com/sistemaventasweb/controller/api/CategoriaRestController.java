package com.sistemaventasweb.controller.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sistemaventasweb.dto.CategoriaRequest;
import com.sistemaventasweb.dto.response.CategoriaResponse;
import com.sistemaventasweb.service.ICategoriaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/*
 * CategoriaRestController (S4/S5) — delega exclusivamente en ICategoriaService
 * y responde CategoriaResponse (nunca la entidad).
 */
@RestController
@RequestMapping("/api/categorias")
@RequiredArgsConstructor
public class CategoriaRestController {

	private final ICategoriaService categoriaService;

	@GetMapping
	public List<CategoriaResponse> listar() {
		return categoriaService.listar();
	}

	@GetMapping("/{id}")
	public CategoriaResponse obtener(@PathVariable Long id) {
		return categoriaService.obtenerPorId(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CategoriaResponse crear(@Valid @RequestBody CategoriaRequest request) {
		return categoriaService.crear(request);
	}

	@PutMapping("/{id}")
	public CategoriaResponse actualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest request) {
		return categoriaService.actualizar(id, request);
	}

	/** Eliminacion logica (activo = false), igual que en el sistema original. */
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void eliminar(@PathVariable Long id) {
		categoriaService.eliminar(id);
	}
}
