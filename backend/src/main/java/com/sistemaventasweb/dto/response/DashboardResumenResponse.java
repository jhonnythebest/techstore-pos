package com.sistemaventasweb.dto.response;

import java.math.BigDecimal;
import java.util.List;

/**
 * JSON de GET /api/dashboard: { totalCategorias, totalProductos, totalClientes,
 * valorInventario, ventasHoy, ventasMes, totalVentas, totalProductosVendidos,
 * productosStockBajo, ventasRecientes, topProductos, ventasPorDia } — contrato
 * exacto con DashboardResumen en models.ts.
 */
public record DashboardResumenResponse(long totalCategorias, long totalProductos, long totalClientes,
		BigDecimal valorInventario, long ventasHoy, BigDecimal ventasMes, long totalVentas,
		long totalProductosVendidos, List<ProductoResponse> productosStockBajo, List<VentaResponse> ventasRecientes,
		List<TopProductoResponse> topProductos, VentasPorDiaResponse ventasPorDia) {
}
