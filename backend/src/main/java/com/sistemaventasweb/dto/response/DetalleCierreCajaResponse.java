package com.sistemaventasweb.dto.response;

import java.math.BigDecimal;

import com.sistemaventasweb.model.DetalleCierreCaja;

/**
 * JSON de detalle de cierre de caja: { idDetalleCierre, metodoPago,
 * montoEsperado, montoReal, cantidadVentas } — contrato exacto con
 * DetalleCierreCaja en models.ts.
 */
public record DetalleCierreCajaResponse(Long idDetalleCierre, MetodoPagoResponse metodoPago,
		BigDecimal montoEsperado, BigDecimal montoReal, Integer cantidadVentas) {

	public static DetalleCierreCajaResponse from(DetalleCierreCaja detalle) {
		return new DetalleCierreCajaResponse(detalle.getIdDetalleCierre(),
				detalle.getMetodoPago() != null ? MetodoPagoResponse.from(detalle.getMetodoPago()) : null,
				detalle.getMontoEsperado(), detalle.getMontoReal(), detalle.getCantidadVentas());
	}
}
