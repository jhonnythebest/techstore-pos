package com.sistemaventasweb.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistemaventasweb.dto.response.DashboardResumenResponse;
import com.sistemaventasweb.dto.response.ProductoResponse;
import com.sistemaventasweb.dto.response.TopProductoResponse;
import com.sistemaventasweb.dto.response.VentaResponse;
import com.sistemaventasweb.dto.response.VentasPorDiaResponse;
import com.sistemaventasweb.model.Producto;
import com.sistemaventasweb.model.Venta;
import com.sistemaventasweb.repository.CategoriaRepository;
import com.sistemaventasweb.repository.ClienteRepository;
import com.sistemaventasweb.repository.DetalleVentaRepository;
import com.sistemaventasweb.repository.ProductoRepository;
import com.sistemaventasweb.repository.VentaRepository;

import lombok.RequiredArgsConstructor;

/*
 * DashboardService (S4) — indicadores del panel principal. Implementa
 * IDashboardService y devuelve el DashboardResumenResponse con el contrato
 * exacto de models.ts.
 */
@Service
@RequiredArgsConstructor
public class DashboardService implements IDashboardService {

	private final VentaRepository ventaRepository;
	private final DetalleVentaRepository detalleVentaRepository;
	private final ClienteRepository clienteRepository;
	private final ProductoRepository productoRepository;
	private final CategoriaRepository categoriaRepository;

	@Override
	@Transactional(readOnly = true)
	public DashboardResumenResponse resumen() {
		List<Producto> activos = productoRepository.findByActivoTrue();

		// Valor del inventario: precio de venta x stock de cada producto activo
		BigDecimal valorInventario = activos.stream()
				.map(p -> p.getPrecio().multiply(BigDecimal.valueOf(p.getStock())))
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		LocalDateTime inicioHoy = LocalDate.now().atStartOfDay();
		LocalDateTime inicioMes = LocalDate.now().withDayOfMonth(1).atStartOfDay();

		List<ProductoResponse> productosStockBajo = productoRepository.productosStockBajo().stream()
				.map(ProductoResponse::from).toList();

		List<VentaResponse> ventasRecientes = ventaRepository
				.findTop5ByOrderByFechaRegistroDesc(PageRequest.of(0, 5)).stream().map(VentaResponse::from).toList();

		List<TopProductoResponse> topProductos = new ArrayList<>();
		for (Object[] fila : detalleVentaRepository.findTopProductos(PageRequest.of(0, 5))) {
			topProductos.add(new TopProductoResponse((String) fila[0], (Long) fila[1]));
		}

		return new DashboardResumenResponse(
				categoriaRepository.findByActivoTrue().size(),
				activos.size(),
				clienteRepository.findByActivoTrue().size(),
				valorInventario,
				ventaRepository.countVentasDesde(inicioHoy),
				ventaRepository.sumTotalDesde(inicioMes),
				ventaRepository.count(),
				detalleVentaRepository.totalProductosVendidos(),
				productosStockBajo,
				ventasRecientes,
				topProductos,
				ventasPorDia());
	}

	/** Total vendido por dia en los ultimos 7 dias (para la grafica). */
	private VentasPorDiaResponse ventasPorDia() {
		List<String> labels = new ArrayList<>();
		List<BigDecimal> datos = new ArrayList<>();

		for (int i = 6; i >= 0; i--) {
			LocalDate dia = LocalDate.now().minusDays(i);
			LocalDateTime inicio = dia.atStartOfDay();
			LocalDateTime fin = dia.atTime(LocalTime.MAX);

			List<Venta> ventasDia = ventaRepository.findByFechaRegistroBetween(inicio, fin);
			BigDecimal totalDia = ventasDia.stream().map(Venta::getTotal).filter(total -> total != null)
					.reduce(BigDecimal.ZERO, BigDecimal::add);

			labels.add(dia.getDayOfMonth() + "/" + dia.getMonthValue());
			datos.add(totalDia);
		}

		return new VentasPorDiaResponse(labels, datos);
	}
}
