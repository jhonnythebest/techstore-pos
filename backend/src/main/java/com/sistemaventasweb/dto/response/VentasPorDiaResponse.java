package com.sistemaventasweb.dto.response;

import java.math.BigDecimal;
import java.util.List;

/**
 * Datos de la grafica de ventas por dia: { labels, datos } — contrato exacto
 * con DashboardResumen.ventasPorDia en models.ts.
 */
public record VentasPorDiaResponse(List<String> labels, List<BigDecimal> datos) {
}
