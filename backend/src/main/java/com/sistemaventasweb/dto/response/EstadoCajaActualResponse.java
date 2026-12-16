package com.sistemaventasweb.dto.response;

import java.math.BigDecimal;
import java.util.List;

/**
 * JSON de GET /api/caja/actual: { abierta, cierre, totalVentasTurno,
 * montoVentasTurno, montoEsperadoActual, desgloseMetodos } — contrato exacto
 * con EstadoCajaActual en models.ts.
 */
public record EstadoCajaActualResponse(boolean abierta, CierreCajaResponse cierre, Integer totalVentasTurno,
		BigDecimal montoVentasTurno, BigDecimal montoEsperadoActual, List<DesgloseMetodoResponse> desgloseMetodos) {
}
