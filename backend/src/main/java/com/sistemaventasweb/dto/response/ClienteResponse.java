package com.sistemaventasweb.dto.response;

import com.sistemaventasweb.model.Cliente;

/**
 * JSON de cliente: { idCliente, tipoDocumento, numeroDocumento, nombre,
 * direccion, telefono, email, activo } — contrato exacto con Cliente en
 * frontend/src/app/core/models.ts.
 */
public record ClienteResponse(Long idCliente, String tipoDocumento, String numeroDocumento, String nombre,
		String direccion, String telefono, String email, Boolean activo) {

	public static ClienteResponse from(Cliente cliente) {
		return new ClienteResponse(cliente.getIdCliente(), cliente.getTipoDocumento(), cliente.getNumeroDocumento(),
				cliente.getNombre(), cliente.getDireccion(), cliente.getTelefono(), cliente.getEmail(),
				cliente.getActivo());
	}
}
