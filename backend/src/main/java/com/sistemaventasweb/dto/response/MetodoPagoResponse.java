package com.sistemaventasweb.dto.response;

import com.sistemaventasweb.model.MetodoPago;

/**
 * JSON de metodo de pago: { idMetodoPago, descripcion, activo } — contrato
 * exacto con MetodoPago en frontend/src/app/core/models.ts.
 */
public record MetodoPagoResponse(Long idMetodoPago, String descripcion, Boolean activo) {

	public static MetodoPagoResponse from(MetodoPago metodoPago) {
		return new MetodoPagoResponse(metodoPago.getIdMetodoPago(), metodoPago.getDescripcion(),
				metodoPago.getActivo());
	}
}
