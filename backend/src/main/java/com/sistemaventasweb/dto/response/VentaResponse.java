package com.sistemaventasweb.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.sistemaventasweb.model.Venta;

/**
 * JSON de venta: { idVenta, serie, numero, usuario, cliente, metodoPago,
 * tipoDocumento, subtotal, igv, total, importeRecibido, importeCambio, activo,
 * fechaRegistro, detalleVentas } — contrato exacto con Venta en models.ts.
 */
public record VentaResponse(Long idVenta, String serie, Long numero, UsuarioResumenResponse usuario,
		ClienteResponse cliente, MetodoPagoResponse metodoPago, String tipoDocumento, BigDecimal subtotal,
		BigDecimal igv, BigDecimal total, BigDecimal importeRecibido, BigDecimal importeCambio, Boolean activo,
		LocalDateTime fechaRegistro, List<DetalleVentaResponse> detalleVentas) {

	public static VentaResponse from(Venta venta) {
		return new VentaResponse(venta.getIdVenta(), venta.getSerie(), venta.getNumero(),
				venta.getUsuario() != null ? UsuarioResumenResponse.from(venta.getUsuario()) : null,
				venta.getCliente() != null ? ClienteResponse.from(venta.getCliente()) : null,
				venta.getMetodoPago() != null ? MetodoPagoResponse.from(venta.getMetodoPago()) : null,
				venta.getTipoDocumento(), venta.getSubtotal(), venta.getIgv(), venta.getTotal(),
				venta.getImporteRecibido(), venta.getImporteCambio(), venta.getActivo(), venta.getFechaRegistro(),
				venta.getDetalleVentas() != null
						? venta.getDetalleVentas().stream().map(DetalleVentaResponse::from).toList()
						: List.of());
	}
}
