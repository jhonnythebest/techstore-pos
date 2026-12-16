package com.sistemaventasweb.dto.response;

import com.sistemaventasweb.model.Usuario;

/**
 * Usuario embebido dentro de Venta y CierreCaja: { idUsuario, nombres,
 * apellidos, correo } — contrato exacto con models.ts.
 */
public record UsuarioResumenResponse(Long idUsuario, String nombres, String apellidos, String correo) {

	public static UsuarioResumenResponse from(Usuario usuario) {
		return new UsuarioResumenResponse(usuario.getIdUsuario(), usuario.getNombres(), usuario.getApellidos(),
				usuario.getCorreo());
	}
}
