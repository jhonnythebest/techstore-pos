package com.sistemaventasweb.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.sistemaventasweb.model.CierreCaja;

/**
 * JSON de cierre de caja: { idCierre, usuario, fechaApertura, fechaCierre,
 * montoApertura, montoEsperado, montoReal, diferencia, totalVentas,
 * observaciones, estado, detalles } — contrato exacto con CierreCaja en
 * models.ts.
 */
public record CierreCajaResponse(Long idCierre, UsuarioResumenResponse usuario, LocalDateTime fechaApertura,
		LocalDateTime fechaCierre, BigDecimal montoApertura, BigDecimal montoEsperado, BigDecimal montoReal,
		BigDecimal diferencia, Integer totalVentas, String observaciones, String estado,
		List<DetalleCierreCajaResponse> detalles) {

	public static CierreCajaResponse from(CierreCaja cierre) {
		return new CierreCajaResponse(cierre.getIdCierre(),
				cierre.getUsuario() != null ? UsuarioResumenResponse.from(cierre.getUsuario()) : null,
				cierre.getFechaApertura(), cierre.getFechaCierre(), cierre.getMontoApertura(),
				cierre.getMontoEsperado(), cierre.getMontoReal(), cierre.getDiferencia(), cierre.getTotalVentas(),
				cierre.getObservaciones(), cierre.getEstado(),
				cierre.getDetalles() != null
						? cierre.getDetalles().stream().map(DetalleCierreCajaResponse::from).toList()
						: List.of());
	}
}
