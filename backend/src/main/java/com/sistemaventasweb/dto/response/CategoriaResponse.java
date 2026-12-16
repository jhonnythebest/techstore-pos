package com.sistemaventasweb.dto.response;

import com.sistemaventasweb.model.Categoria;

/**
 * JSON de categoria: { idCategoria, descripcion, activo } — contrato exacto
 * con Categoria en frontend/src/app/core/models.ts.
 */
public record CategoriaResponse(Long idCategoria, String descripcion, Boolean activo) {

	public static CategoriaResponse from(Categoria categoria) {
		return new CategoriaResponse(categoria.getIdCategoria(), categoria.getDescripcion(), categoria.getActivo());
	}
}
