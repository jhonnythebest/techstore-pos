package com.sistemaventasweb.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistemaventasweb.dto.CierreCajaRequest;
import com.sistemaventasweb.dto.response.CierreCajaResponse;
import com.sistemaventasweb.dto.response.DesgloseMetodoResponse;
import com.sistemaventasweb.dto.response.EstadoCajaActualResponse;
import com.sistemaventasweb.exception.BusinessConflictException;
import com.sistemaventasweb.exception.ResourceNotFoundException;
import com.sistemaventasweb.model.CierreCaja;
import com.sistemaventasweb.model.DetalleCierreCaja;
import com.sistemaventasweb.model.MetodoPago;
import com.sistemaventasweb.model.Usuario;
import com.sistemaventasweb.model.Venta;
import com.sistemaventasweb.repository.CierreCajaRepository;
import com.sistemaventasweb.repository.DetalleCierreCajaRepository;
import com.sistemaventasweb.repository.UsuarioRepository;
import com.sistemaventasweb.repository.VentaRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CierreCajaService implements ICierreCajaService {

	private final CierreCajaRepository cierreCajaRepository;
	private final DetalleCierreCajaRepository detalleCierreCajaRepository;
	private final VentaRepository ventaRepository;
	private final UsuarioRepository usuarioRepository;

	@Override
	@Transactional(readOnly = true)
	public List<CierreCajaResponse> listar() {
		return cierreCajaRepository.findAll(Sort.by(Sort.Direction.DESC, "fechaApertura")).stream()
				.map(CierreCajaResponse::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public EstadoCajaActualResponse estadoActual(String correoUsuario) {
		Usuario usuario = buscarUsuario(correoUsuario);
		CierreCaja abierta = buscarAbierto(usuario.getIdUsuario());

		if (abierta == null) {
			return new EstadoCajaActualResponse(false, null, null, null, null, null);
		}

		List<Venta> ventas = ventaRepository.findByFechaRegistroBetweenAndActivoTrue(abierta.getFechaApertura(),
				LocalDateTime.now());
		BigDecimal montoVentas = ventas.stream().map(Venta::getTotal).filter(Objects::nonNull)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		Map<MetodoPago, List<Venta>> ventasPorMetodo = ventas.stream().filter(v -> v.getMetodoPago() != null)
				.collect(Collectors.groupingBy(Venta::getMetodoPago));

		List<DesgloseMetodoResponse> desglose = new ArrayList<>();
		for (Map.Entry<MetodoPago, List<Venta>> entry : ventasPorMetodo.entrySet()) {
			BigDecimal totalMetodo = entry.getValue().stream().map(Venta::getTotal).filter(Objects::nonNull)
					.reduce(BigDecimal.ZERO, BigDecimal::add);
			desglose.add(new DesgloseMetodoResponse(entry.getKey().getDescripcion(), entry.getValue().size(),
					totalMetodo));
		}

		return new EstadoCajaActualResponse(true, CierreCajaResponse.from(abierta), ventas.size(), montoVentas,
				abierta.getMontoApertura().add(montoVentas), desglose);
	}

	@Override
	@Transactional
	public CierreCajaResponse abrir(String correoUsuario, BigDecimal montoApertura) {
		Usuario usuario = buscarUsuario(correoUsuario);
		if (buscarAbierto(usuario.getIdUsuario()) != null) {
			throw new BusinessConflictException(
					"Ya tiene una caja abierta. Debe cerrarla antes de abrir una nueva.");
		}

		CierreCaja cierre = CierreCaja.builder()
				.usuario(usuario)
				.fechaApertura(LocalDateTime.now())
				.montoApertura(montoApertura)
				.estado("ABIERTO")
				.build();

		return CierreCajaResponse.from(cierreCajaRepository.save(cierre));
	}

	@Override
	@Transactional
	public CierreCajaResponse cerrar(Long idCierre, CierreCajaRequest request) {
		CierreCaja cierre = cierreCajaRepository.findById(idCierre)
				.orElseThrow(() -> new ResourceNotFoundException("Cierre de caja no encontrado"));

		if ("CERRADO".equals(cierre.getEstado())) {
			throw new BusinessConflictException("Esta caja ya fue cerrada");
		}

		LocalDateTime desde = cierre.getFechaApertura();
		LocalDateTime hasta = LocalDateTime.now();
		List<Venta> ventas = ventaRepository.findByFechaRegistroBetweenAndActivoTrue(desde, hasta);

		BigDecimal totalVentas = BigDecimal.ZERO;
		for (Venta v : ventas) {
			totalVentas = totalVentas.add(v.getTotal() != null ? v.getTotal() : BigDecimal.ZERO);
		}

		BigDecimal montoEsperado = cierre.getMontoApertura().add(totalVentas);

		Map<MetodoPago, List<Venta>> ventasPorMetodo = ventas.stream().filter(v -> v.getMetodoPago() != null)
				.collect(Collectors.groupingBy(Venta::getMetodoPago));

		for (Map.Entry<MetodoPago, List<Venta>> entry : ventasPorMetodo.entrySet()) {
			MetodoPago metodo = entry.getKey();
			List<Venta> ventasMetodo = entry.getValue();

			BigDecimal montoMetodo = ventasMetodo.stream().map(Venta::getTotal).filter(Objects::nonNull)
					.reduce(BigDecimal.ZERO, BigDecimal::add);

			DetalleCierreCaja detalle = DetalleCierreCaja.builder()
					.cierreCaja(cierre)
					.metodoPago(metodo)
					.montoEsperado(montoMetodo)
					.montoReal(montoMetodo)
					.cantidadVentas(ventasMetodo.size())
					.build();

			detalleCierreCajaRepository.save(detalle);
		}

		cierre.setFechaCierre(hasta);
		cierre.setMontoEsperado(montoEsperado);
		cierre.setMontoReal(request.montoReal());
		cierre.setDiferencia(request.montoReal().subtract(montoEsperado));
		cierre.setTotalVentas(ventas.size());
		cierre.setObservaciones(request.observaciones());
		cierre.setEstado("CERRADO");

		return CierreCajaResponse.from(cierreCajaRepository.save(cierre));
	}

	private CierreCaja buscarAbierto(Long idUsuario) {
		List<CierreCaja> abiertos = cierreCajaRepository.findByUsuarioIdUsuarioAndEstado(idUsuario, "ABIERTO");
		return abiertos.isEmpty() ? null : abiertos.get(0);
	}

	private Usuario buscarUsuario(String correoUsuario) {
		return usuarioRepository.findByCorreo(correoUsuario)
				.orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Usuario no encontrado"));
	}
}
