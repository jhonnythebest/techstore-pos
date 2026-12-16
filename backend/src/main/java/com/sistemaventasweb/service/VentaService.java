package com.sistemaventasweb.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistemaventasweb.dto.VentaRequest;
import com.sistemaventasweb.dto.response.VentaResponse;
import com.sistemaventasweb.exception.BadRequestException;
import com.sistemaventasweb.exception.BusinessConflictException;
import com.sistemaventasweb.exception.ResourceNotFoundException;
import com.sistemaventasweb.model.Cliente;
import com.sistemaventasweb.model.ComprobanteNumero;
import com.sistemaventasweb.model.DetalleVenta;
import com.sistemaventasweb.model.MetodoPago;
import com.sistemaventasweb.model.Producto;
import com.sistemaventasweb.model.Usuario;
import com.sistemaventasweb.model.Venta;
import com.sistemaventasweb.repository.CierreCajaRepository;
import com.sistemaventasweb.repository.ClienteRepository;
import com.sistemaventasweb.repository.ComprobanteNumeroRepository;
import com.sistemaventasweb.repository.MetodoPagoRepository;
import com.sistemaventasweb.repository.ProductoRepository;
import com.sistemaventasweb.repository.UsuarioRepository;
import com.sistemaventasweb.repository.VentaRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class VentaService implements IVentaService {

	private static final BigDecimal IGV_TASA = new BigDecimal("0.18");

	private final VentaRepository ventaRepository;
	private final ProductoRepository productoRepository;
	private final ComprobanteNumeroRepository comprobanteNumeroRepository;
	private final ClienteRepository clienteRepository;
	private final MetodoPagoRepository metodoPagoRepository;
	private final UsuarioRepository usuarioRepository;
	private final CierreCajaRepository cierreCajaRepository;

	@Override
	@Transactional
	public VentaResponse registrar(VentaRequest request, String correoUsuario) {
		// ========== PASO 1: Resolver usuario y validar caja abierta ==========
		Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
				.orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Usuario no encontrado"));

		if (cierreCajaRepository.findByUsuarioIdUsuarioAndEstado(usuario.getIdUsuario(), "ABIERTO").isEmpty()) {
			throw new BusinessConflictException("Debe abrir caja antes de registrar una venta");
		}

		MetodoPago metodoPago = metodoPagoRepository.findById(request.idMetodoPago())
				.orElseThrow(() -> new BadRequestException("Metodo de pago invalido"));

		Cliente cliente = null;
		if (request.idCliente() != null) {
			cliente = clienteRepository.findById(request.idCliente())
					.orElseThrow(() -> new BadRequestException("Cliente no encontrado"));
		}

		String tipoDoc = request.tipoDocumento().trim().toUpperCase();
		if ("FACTURA".equals(tipoDoc) && (cliente == null || cliente.getNumeroDocumento() == null
				|| cliente.getNumeroDocumento().length() != 11)) {
			throw new BadRequestException("Para emitir FACTURA debe seleccionar un cliente con RUC (11 digitos)");
		}

		Venta venta = new Venta();
		venta.setUsuario(usuario);
		venta.setCliente(cliente);
		venta.setMetodoPago(metodoPago);
		venta.setTipoDocumento(tipoDoc);
		venta.setImporteRecibido(
				request.importeRecibido() != null ? request.importeRecibido() : BigDecimal.ZERO);

		List<DetalleVenta> detalles = new ArrayList<>();
		for (VentaRequest.Item item : request.items()) {
			DetalleVenta detalle = new DetalleVenta();
			Producto producto = new Producto();
			producto.setIdProducto(item.idProducto());
			detalle.setProducto(producto);
			detalle.setCantidad(item.cantidad());
			detalles.add(detalle);
		}
		venta.setDetalleVentas(detalles);

		// ========== PASO 2: Generar numeracion correlativa ==========
		ComprobanteNumero comprobante = comprobanteNumeroRepository.findByTipoDocumentoForUpdate(tipoDoc)
				.orElseThrow(() -> new IllegalStateException("No se configuró numeración para: " + tipoDoc));

		Long siguienteNumero = comprobante.getUltimoNumero() + 1;
		comprobante.setUltimoNumero(siguienteNumero);
		comprobanteNumeroRepository.save(comprobante);

		venta.setSerie(comprobante.getSerie());
		venta.setNumero(siguienteNumero);
		venta.setFechaRegistro(LocalDateTime.now());

		BigDecimal total = BigDecimal.ZERO;

		// ========== PASO 3: Procesar cada producto del carrito ==========
		for (DetalleVenta detalle : venta.getDetalleVentas()) {
			Producto producto = productoRepository.findByIdForUpdate(detalle.getProducto().getIdProducto())
					.orElseThrow(() -> new BadRequestException(
							"Producto no encontrado: ID " + detalle.getProducto().getIdProducto()));

			if (!producto.getActivo()) {
				throw new BadRequestException("El producto '" + producto.getNombre() + "' está inactivo");
			}

			if (producto.getStock() < detalle.getCantidad()) {
				throw new BadRequestException("Stock insuficiente para '" + producto.getNombre() + "'. Disponible: "
						+ producto.getStock() + ", Solicitado: " + detalle.getCantidad());
			}

			detalle.setVenta(venta);
			detalle.setProducto(producto);
			detalle.setPrecioUnidad(producto.getPrecio());
			detalle.setImporteTotal(producto.getPrecio().multiply(BigDecimal.valueOf(detalle.getCantidad())));
			detalle.setFechaRegistro(LocalDateTime.now());

			producto.setStock(producto.getStock() - detalle.getCantidad());
			productoRepository.save(producto);

			total = total.add(detalle.getImporteTotal());
		}

		// ========== PASO 4: Calcular IGV ==========
		BigDecimal subtotal = total.divide(BigDecimal.ONE.add(IGV_TASA), 2, RoundingMode.HALF_UP);
		BigDecimal igv = total.subtract(subtotal);

		venta.setTotal(total);
		venta.setSubtotal(subtotal);
		venta.setIgv(igv);
		venta.setActivo(true);

		if (!"Efectivo".equalsIgnoreCase(metodoPago.getDescripcion()) && venta.getImporteRecibido()
				.compareTo(BigDecimal.ZERO) == 0) {
			venta.setImporteRecibido(total);
			venta.setImporteCambio(BigDecimal.ZERO);
		} else {
			venta.setImporteCambio(venta.getImporteRecibido().subtract(total));
		}

		try {
			return VentaResponse.from(ventaRepository.save(venta));
		} catch (ObjectOptimisticLockingFailureException e) {
			throw new BusinessConflictException(
					"Conflicto de concurrencia: otro vendedor está procesando el mismo producto. Intente nuevamente.");
		}
	}

	@Override
	@Transactional
	public VentaResponse anular(Long id) {
		Venta venta = ventaRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada"));

		if (Boolean.FALSE.equals(venta.getActivo())) {
			throw new BusinessConflictException("La venta ya se encuentra anulada");
		}

		// Reponer el stock de cada producto con bloqueo pesimista
		if (venta.getDetalleVentas() != null) {
			for (DetalleVenta detalle : venta.getDetalleVentas()) {
				Producto producto = productoRepository.findByIdForUpdate(detalle.getProducto().getIdProducto())
						.orElseThrow(() -> new ResourceNotFoundException(
								"Producto no encontrado: ID " + detalle.getProducto().getIdProducto()));
				producto.setStock(producto.getStock() + detalle.getCantidad());
				productoRepository.save(producto);
			}
		}

		venta.setActivo(false);
		return VentaResponse.from(ventaRepository.save(venta));
	}

	@Override
	@Transactional(readOnly = true)
	public List<VentaResponse> listar() {
		return ventaRepository.findAll(Sort.by(Sort.Direction.DESC, "fechaRegistro")).stream()
				.map(VentaResponse::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public VentaResponse obtenerPorId(Long id) {
		return ventaRepository.findById(id)
				.map(VentaResponse::from)
				.orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada"));
	}
}
