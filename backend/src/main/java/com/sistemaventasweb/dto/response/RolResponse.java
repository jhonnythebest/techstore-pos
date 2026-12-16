package com.sistemaventasweb.dto.response;

import com.sistemaventasweb.model.Rol;

/**
 * JSON de rol: { idRol, descripcion, activo } — contrato exacto con Rol en
 * frontend/src/app/core/models.ts.
 */
public record RolResponse(Long idRol, String descripcion, Boolean activo) {

	public static RolResponse from(Rol rol) {
		return new RolResponse(rol.getIdRol(), rol.getDescripcion(), rol.getActivo());
	}
}
