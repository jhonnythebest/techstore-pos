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
import com.sistemaventasweb.model.CierreCaja;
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

/*
 * VentaService — El "cerebro" del POS. Implementa IVentaService (S4).
 *
 * Esta clase contiene la logica de negocio para registrar una venta:
 * es lo que pasa cuando el cajero presiona "COBRAR" (F12).
 *
 * Tasa del IGV en Peru: 18% (0.18). Se usa BigDecimal (nunca double) para
 * dinero: double tiene errores de punto flotante (0.1 + 0.2 = 0.30000000000000004).
 */
@Service
@RequiredArgsConstructor
public class VentaService implements IVentaService {

	private static final BigDecimal IGV_TASA = new BigDecimal("0.18");

	private final VentaRepository ventaRepository;
	private final ProductoRepository productoRepository;
	private final CierreCajaRepository cierreCajaRepository;
	private final ComprobanteNumeroRepository comprobanteNumeroRepository;
	private final ClienteRepository clienteRepository;
	private final MetodoPagoRepository metodoPagoRepository;
	private final UsuarioRepository usuarioRepository;

	/*
	 * registrar() — Registra una venta completa.
	 *
	 * @Transactional = TODO el metodo corre dentro de una transaccion.
	 * Si algo falla a la mitad (ej: se desconto stock pero fallo al guardar
	 * la venta), TODO se reversa (rollback). Sin esto, quedaria un producto
	 * con stock descontado pero sin venta registrada (datos inconsistentes).
	 */
	@Override
	@Transactional
	public VentaResponse registrar(VentaRequest request, String correoUsuario) {
		// ========== PASO 1: Resolver usuario y datos del comprobante ==========
		Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
				.orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Usuario no encontrado"));

		MetodoPago metodoPago = metodoPagoRepository.findById(request.idMetodoPago())
				.orElseThrow(() -> new BadRequestException("Método de pago inválido"));

		Cliente cliente = null;
		if (request.idCliente() != null) {
			cliente = clienteRepository.findById(request.idCliente())
					.orElseThrow(() -> new BadRequestException("Cliente no encontrado"));
		}

		// Si es factura, el cliente es obligatorio (se necesita el RUC de 11 digitos)
		String tipoDoc = request.tipoDocumento().trim().toUpperCase();
		if ("FACTURA".equals(tipoDoc) && (cliente == null || cliente.getNumeroDocumento() == null
				|| cliente.getNumeroDocumento().length() != 11)) {
			throw new BadRequestException("Para emitir FACTURA debe seleccionar un cliente con RUC (11 dígitos)");
		}

		// Regla de negocio: solo se vende con un turno de caja abierto del usuario.
		CierreCaja turnoAbierto = cierreCajaRepository
				.findFirstByUsuarioIdUsuarioAndEstadoOrderByFechaAperturaDesc(usuario.getIdUsuario(), "ABIERTO")
				.orElseThrow(() -> new BusinessConflictException("Debe abrir una caja antes de registrar una venta"));

		Venta venta = new Venta();
		venta.setUsuario(usuario);
		venta.setCliente(cliente);
		venta.setMetodoPago(metodoPago);
		venta.setCierreCaja(turnoAbierto);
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
		/*
		 * En Peru, cada comprobante (Boleta/Factura) tiene serie y numero.
		 * Ejemplo: B001-00000042.
		 *
		 * findByTipoDocumentoForUpdate() usa PESSIMISTIC LOCKING: bloquea la
		 * fila en la BD para que NADIE mas pueda leerla hasta que terminemos.
		 * Esto evita que dos vendedores obtengan el MISMO numero.
		 */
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
			/*
			 * findByIdForUpdate() = PESSIMISTIC LOCKING en el producto.
			 * Ejemplo: quedan 2 laptops. Vendedor A y B intentan vender 2 c/u.
			 *   Sin lock: ambos ven stock=2, ambos descuentan 2, stock queda -2 (ERROR)
			 *   Con lock: A bloquea, vende 2, stock=0. B intenta, stock insuficiente.
			 */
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

			/*
			 * Copiamos el precio actual del producto al detalle para que la
			 * venta historica conserve el precio al que se vendio.
			 */
			detalle.setVenta(venta);
			detalle.setProducto(producto);
			detalle.setPrecioUnidad(producto.getPrecio());
			detalle.setImporteTotal(producto.getPrecio().multiply(BigDecimal.valueOf(detalle.getCantidad())));
			detalle.setFechaRegistro(LocalDateTime.now());

			// Descontar stock: si habia 10 y vendimos 3, queda 7
			producto.setStock(producto.getStock() - detalle.getCantidad());
			productoRepository.save(producto);

			total = total.add(detalle.getImporteTotal());
		}

		// ========== PASO 4: Calcular IGV ==========
		/*
		 * El IGV en Peru es 18% y YA ESTA INCLUIDO en el precio.
		 *   subtotal = total / 1.18  (precio sin IGV)
		 *   igv = total - subtotal   (el impuesto)
		 * Ejemplo con total = S/ 118.00: subtotal = 100.00, igv = 18.00.
		 */
		BigDecimal subtotal = total.divide(BigDecimal.ONE.add(IGV_TASA), 2, RoundingMode.HALF_UP);
		BigDecimal igv = total.subtract(subtotal);

		venta.setTotal(total);
		venta.setSubtotal(subtotal);
		venta.setIgv(igv);
		venta.setActivo(true);

		/*
		 * Cambio: en pagos no efectivos sin monto entregado, se asume que se
		 * pago exacto (importeRecibido = total, cambio = 0).
		 */
		if (!"Efectivo".equalsIgnoreCase(metodoPago.getDescripcion()) && venta.getImporteRecibido()
				.compareTo(BigDecimal.ZERO) == 0) {
			venta.setImporteRecibido(total);
		}
		if (venta.getImporteRecibido().compareTo(total) < 0) {
			throw new BadRequestException("El importe recibido es insuficiente para cubrir el total de la venta");
		}
		venta.setImporteCambio(venta.getImporteRecibido().subtract(total));

		try {
			return VentaResponse.from(ventaRepository.save(venta));
		} catch (ObjectOptimisticLockingFailureException e) {
			/*
			 * Esto pasa cuando @Version detecta un conflicto: el admin cambio
			 * el precio mientras el vendedor procesaba la venta. En vez de
			 * corromper los datos, se pide reintentar.
			 */
			throw new BusinessConflictException(
					"Conflicto de concurrencia: otro vendedor está procesando el mismo producto. Intente nuevamente.");
		}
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
