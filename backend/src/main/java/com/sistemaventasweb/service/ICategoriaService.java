package com.sistemaventasweb.service;

import java.util.List;

import com.sistemaventasweb.dto.CategoriaRequest;
import com.sistemaventasweb.dto.response.CategoriaResponse;

/**
 * ICategoriaService (S4) — logica de negocio de categorias.
 */
public interface ICategoriaService {

	List<CategoriaResponse> listar();

	CategoriaResponse obtenerPorId(Long id);

	CategoriaResponse crear(CategoriaRequest request);

	CategoriaResponse actualizar(Long id, CategoriaRequest request);

	/** Eliminacion logica (activo = false). */
	void eliminar(Long id);
}
