package com.sistemaventasweb.controller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import com.sistemaventasweb.model.Categoria;
import com.sistemaventasweb.model.ComprobanteNumero;
import com.sistemaventasweb.model.MetodoPago;
import com.sistemaventasweb.model.Producto;
import com.sistemaventasweb.repository.CategoriaRepository;
import com.sistemaventasweb.repository.ComprobanteNumeroRepository;
import com.sistemaventasweb.repository.MetodoPagoRepository;
import com.sistemaventasweb.repository.ProductoRepository;
import com.sistemaventasweb.repository.VentaRepository;

/*
 * VentaIntegrationTest (S9) — POST /api/ventas con JWT: la venta y su detalle
 * se persisten en BD, el stock se descuenta y la numeracion correlativa
 * (BOLETA/F001) se genera desde comprobante_numero.
 */
class VentaIntegrationTest extends ApiIntegrationTestBase {

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private ProductoRepository productoRepository;

	@Autowired
	private MetodoPagoRepository metodoPagoRepository;

	@Autowired
	private ComprobanteNumeroRepository comprobanteNumeroRepository;

	@Autowired
	private VentaRepository ventaRepository;

	private Long guardarProducto(String codigo, int stock) {
		Categoria categoria = categoriaRepository
				.save(Categoria.builder().descripcion("Integracion Ventas " + codigo).activo(true).build());
		return productoRepository
				.save(Producto.builder().codigo(codigo).nombre("Producto " + codigo).descripcion("Venta")
						.precioCompra(new BigDecimal("80")).precio(new BigDecimal("100")).stock(stock)
						.stockMinimo(2).categoria(categoria).activo(true).build())
				.getIdProducto();
	}

	private Long guardarMetodoPago(String descripcion) {
		return metodoPagoRepository.findAll().stream()
				.filter(m -> descripcion.equals(m.getDescripcion())).findFirst()
				.orElseGet(() -> metodoPagoRepository
						.save(MetodoPago.builder().descripcion(descripcion).activo(true).build()))
				.getIdMetodoPago();
	}

	private void guardarComprobante(String tipoDocumento, String serie, long ultimoNumero) {
		if (comprobanteNumeroRepository.findAll().stream()
				.noneMatch(c -> tipoDocumento.equals(c.getTipoDocumento()))) {
			comprobanteNumeroRepository.save(ComprobanteNumero.builder().tipoDocumento(tipoDocumento).serie(serie)
					.ultimoNumero(ultimoNumero).build());
		}
	}

	private Map<String, Object> venta(Long idMetodoPago, Long idProducto, int cantidad, BigDecimal importeRecibido) {
		Map<String, Object> item = new HashMap<>();
		item.put("idProducto", idProducto);
		item.put("cantidad", cantidad);

		Map<String, Object> cuerpo = new HashMap<>();
		cuerpo.put("idCliente", null);
		cuerpo.put("idMetodoPago", idMetodoPago);
		cuerpo.put("tipoDocumento", "BOLETA");
		cuerpo.put("importeRecibido", importeRecibido);
		cuerpo.put("items", List.of(item));
		return cuerpo;
	}

	private void abrirCaja(String token) throws Exception {
		mockMvc.perform(post("/api/caja/abrir").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoApertura\":100}"))
				.andExpect(status().isCreated());
	}

	@Test
	void registrarVenta_persisteCabeceraDetallesYDescuentaStock() throws Exception {
		guardarUsuario("ven-vendedor@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("ven-vendedor@test.com", "Clave123");
		abrirCaja(token);
		guardarComprobante("BOLETA", "B001", 0L);
		long numeroEsperado = comprobanteNumeroRepository.findAll().stream()
				.filter(c -> "BOLETA".equals(c.getTipoDocumento())).findFirst().orElseThrow().getUltimoNumero() + 1;
		Long idMetodoPago = guardarMetodoPago("Efectivo");
		Long idProducto = guardarProducto("VEN-P001", 10);

		mockMvc.perform(post("/api/ventas").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(venta(idMetodoPago, idProducto, 2, new BigDecimal("500")))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.idVenta").isNumber())
				.andExpect(jsonPath("$.serie").value("B001"))
				.andExpect(jsonPath("$.numero").value((int) numeroEsperado))
				.andExpect(jsonPath("$.tipoDocumento").value("BOLETA"))
				.andExpect(jsonPath("$.total").value(200))
				.andExpect(jsonPath("$.importeRecibido").value(500))
				.andExpect(jsonPath("$.importeCambio").value(300))
				.andExpect(jsonPath("$.usuario.correo").value("ven-vendedor@test.com"))
				.andExpect(jsonPath("$.usuario.idUsuario").isNumber())
				.andExpect(jsonPath("$.detalleVentas[0].cantidad").value(2))
				.andExpect(jsonPath("$.detalleVentas[0].precioUnidad").value(100))
				.andExpect(jsonPath("$.detalleVentas[0].importeTotal").value(200))
				.andExpect(jsonPath("$.detalleVentas[0].producto.idProducto").value(idProducto.intValue()))
				.andExpect(jsonPath("$.detalleVentas[0].producto.codigo").value("VEN-P001"));

		// Persistencia en BD: stock descontado (10 - 2)
		assertThat(productoRepository.findById(idProducto).orElseThrow().getStock()).isEqualTo(8);
		// Persistencia en BD: venta con su detalle y numeracion correlativa
		assertThat(ventaRepository.count()).isGreaterThanOrEqualTo(1);
		// La venta queda vinculada al turno de caja abierto del usuario
		assertThat(ventaRepository.findAll()).anyMatch(v -> v.getCierreCaja() != null);
		assertThat(comprobanteNumeroRepository.findAll().stream()
				.filter(c -> "BOLETA".equals(c.getTipoDocumento())).findFirst().orElseThrow().getUltimoNumero())
				.isEqualTo(numeroEsperado);

		// La venta aparece en el listado
		mockMvc.perform(get("/api/ventas").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.serie == 'B001')]").isNotEmpty());
	}

	@Test
	void registrarVentaConStockInsuficiente_responde400YNoPersiste() throws Exception {
		guardarUsuario("ven-vendedor2@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("ven-vendedor2@test.com", "Clave123");
		abrirCaja(token);
		guardarComprobante("BOLETA", "B001", 0L);
		Long idMetodoPago = guardarMetodoPago("Efectivo");
		Long idProducto = guardarProducto("VEN-P002", 3);

		mockMvc.perform(post("/api/ventas").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(venta(idMetodoPago, idProducto, 5, new BigDecimal("1000")))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensaje").exists());

		// El stock no se modifica si la venta fallo
		assertThat(productoRepository.findById(idProducto).orElseThrow().getStock()).isEqualTo(3);
	}

	@Test
	void registrarVentaFacturaSinCliente_responde400() throws Exception {
		guardarUsuario("ven-vendedor3@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("ven-vendedor3@test.com", "Clave123");
		Long idMetodoPago = guardarMetodoPago("Efectivo");
		Long idProducto = guardarProducto("VEN-P003", 10);

		Map<String, Object> cuerpo = venta(idMetodoPago, idProducto, 1, new BigDecimal("100"));
		cuerpo.put("tipoDocumento", "FACTURA");

		mockMvc.perform(post("/api/ventas").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensaje")
						.value("Para emitir FACTURA debe seleccionar un cliente con RUC (11 dígitos)"));
	}

	@Test
	void registrarVentaSinItems_responde400ConErrores() throws Exception {
		String token = obtenerTokenAdmin();

		Map<String, Object> cuerpo = new HashMap<>();
		cuerpo.put("idCliente", null);
		cuerpo.put("idMetodoPago", guardarMetodoPago("Efectivo"));
		cuerpo.put("tipoDocumento", "BOLETA");
		cuerpo.put("importeRecibido", 100);
		cuerpo.put("items", List.of());

		mockMvc.perform(post("/api/ventas").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.items").exists());
	}

	@Test
	void registrarVentaSinToken_responde401() throws Exception {
		mockMvc.perform(get("/api/ventas"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void registrarVentaSinCajaAbierta_responde409YNoDescuentaStock() throws Exception {
		guardarUsuario("ven-vendedor4@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("ven-vendedor4@test.com", "Clave123");
		guardarComprobante("BOLETA", "B001", 0L);
		Long idMetodoPago = guardarMetodoPago("Efectivo");
		Long idProducto = guardarProducto("VEN-P004", 10);

		mockMvc.perform(post("/api/ventas").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(venta(idMetodoPago, idProducto, 2, new BigDecimal("500")))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensaje").value("Debe abrir una caja antes de registrar una venta"));

		assertThat(productoRepository.findById(idProducto).orElseThrow().getStock()).isEqualTo(10);
	}

	@Test
	void registrarVentaConImporteInsuficiente_responde400YNoDescuentaStock() throws Exception {
		guardarUsuario("ven-vendedor5@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("ven-vendedor5@test.com", "Clave123");
		guardarComprobante("BOLETA", "B001", 0L);
		abrirCaja(token);
		Long idMetodoPago = guardarMetodoPago("Efectivo");
		Long idProducto = guardarProducto("VEN-P005", 10);

		// total = 2 x 100 = 200; recibido 150 -> insuficiente
		mockMvc.perform(post("/api/ventas").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(venta(idMetodoPago, idProducto, 2, new BigDecimal("150")))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensaje")
						.value("El importe recibido es insuficiente para cubrir el total de la venta"));

		assertThat(productoRepository.findById(idProducto).orElseThrow().getStock()).isEqualTo(10);
	}
}
