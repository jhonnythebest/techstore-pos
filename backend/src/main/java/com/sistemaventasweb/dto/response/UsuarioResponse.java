package com.sistemaventasweb.dto.response;

import java.time.LocalDateTime;

import com.sistemaventasweb.model.Usuario;

/**
 * JSON de usuario: { idUsuario, nombres, apellidos, correo, rol, activo,
 * fechaRegistro } — contrato exacto con Usuario en
 * frontend/src/app/core/models.ts. La clave NUNCA se expone.
 */
public record UsuarioResponse(Long idUsuario, String nombres, String apellidos, String correo,
		RolResponse rol, Boolean activo, LocalDateTime fechaRegistro) {

	public static UsuarioResponse from(Usuario usuario) {
		return new UsuarioResponse(usuario.getIdUsuario(), usuario.getNombres(), usuario.getApellidos(),
				usuario.getCorreo(), usuario.getRol() != null ? RolResponse.from(usuario.getRol()) : null,
				usuario.getActivo(), usuario.getFechaRegistro());
	}
}
