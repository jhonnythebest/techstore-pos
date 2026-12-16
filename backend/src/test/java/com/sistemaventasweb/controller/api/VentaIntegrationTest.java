package com.sistemaventasweb.controller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import com.sistemaventasweb.model.Categoria;
import com.sistemaventasweb.model.CierreCaja;
import com.sistemaventasweb.model.ComprobanteNumero;
import com.sistemaventasweb.model.MetodoPago;
import com.sistemaventasweb.model.Producto;
import com.sistemaventasweb.model.Usuario;
import com.sistemaventasweb.repository.CategoriaRepository;
import com.sistemaventasweb.repository.CierreCajaRepository;
import com.sistemaventasweb.repository.ComprobanteNumeroRepository;
import com.sistemaventasweb.repository.MetodoPagoRepository;
import com.sistemaventasweb.repository.ProductoRepository;
import com.sistemaventasweb.repository.UsuarioRepository;
import com.sistemaventasweb.repository.VentaRepository;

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

	@Autowired
	private CierreCajaRepository cierreCajaRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	private void abrirCajaPara(String correo) {
		Usuario usuario = usuarioRepository.findByCorreo(correo).orElseThrow();
		if (cierreCajaRepository.findByUsuarioIdUsuarioAndEstado(usuario.getIdUsuario(), "ABIERTO").isEmpty()) {
			cierreCajaRepository.save(CierreCaja.builder()
					.usuario(usuario)
					.fechaApertura(LocalDateTime.now())
					.montoApertura(new BigDecimal("100.00"))
					.estado("ABIERTO")
					.build());
		}
	}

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

	@Test
	void registrarVenta_persisteCabeceraDetallesYDescuentaStock() throws Exception {
		guardarUsuario("ven-vendedor@test.com", "Clave123", "VENDEDOR", true);
		abrirCajaPara("ven-vendedor@test.com");
		String token = obtenerToken("ven-vendedor@test.com", "Clave123");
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

		assertThat(productoRepository.findById(idProducto).orElseThrow().getStock()).isEqualTo(8);
		assertThat(ventaRepository.count()).isGreaterThanOrEqualTo(1);
		assertThat(comprobanteNumeroRepository.findAll().stream()
				.filter(c -> "BOLETA".equals(c.getTipoDocumento())).findFirst().orElseThrow().getUltimoNumero())
				.isEqualTo(numeroEsperado);

		mockMvc.perform(get("/api/ventas").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.serie == 'B001')]").isNotEmpty());
	}

	@Test
	void registrarVentaSinCajaAbierta_responde409() throws Exception {
		guardarUsuario("ven-sincaja@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("ven-sincaja@test.com", "Clave123");
		Long idMetodoPago = guardarMetodoPago("Efectivo");
		Long idProducto = guardarProducto("VEN-SINCAJA", 10);

		mockMvc.perform(post("/api/ventas").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(venta(idMetodoPago, idProducto, 1, new BigDecimal("100")))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensaje").value("Debe abrir caja antes de registrar una venta"));
	}
	@Test
	void anularVentaComoAdmin_revierteStockYMarcaInactiva() throws Exception {
		guardarUsuario("ven-admin-anula@test.com", "Clave123", "ADMINISTRADOR", true);
		abrirCajaPara("ven-admin-anula@test.com");
		String tokenAdmin = obtenerToken("ven-admin-anula@test.com", "Clave123");
		guardarComprobante("BOLETA", "B001", 0L);
		Long idMetodoPago = guardarMetodoPago("Efectivo");
		Long idProducto = guardarProducto("VEN-ANULAR", 10);

		String respuesta = mockMvc.perform(post("/api/ventas").header("Authorization", "Bearer " + tokenAdmin)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(venta(idMetodoPago, idProducto, 3, new BigDecimal("300")))))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();

		long idVenta = objectMapper.readTree(respuesta).get("idVenta").asLong();
		assertThat(productoRepository.findById(idProducto).orElseThrow().getStock()).isEqualTo(7);

		mockMvc.perform(put("/api/ventas/" + idVenta + "/anular").header("Authorization", "Bearer " + tokenAdmin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.activo").value(false));

		assertThat(productoRepository.findById(idProducto).orElseThrow().getStock()).isEqualTo(10);

		mockMvc.perform(put("/api/ventas/" + idVenta + "/anular").header("Authorization", "Bearer " + tokenAdmin))
				.andExpect(status().isConflict());
	}

	@Test
	void anularVentaComoVendedor_responde403() throws Exception {
		guardarUsuario("ven-noanula@test.com", "Clave123", "VENDEDOR", true);
		String tokenVendedor = obtenerToken("ven-noanula@test.com", "Clave123");

		mockMvc.perform(put("/api/ventas/1/anular").header("Authorization", "Bearer " + tokenVendedor))
				.andExpect(status().isForbidden());
	}

	@Test
	void registrarVentaConStockInsuficiente_responde400YNoPersiste() throws Exception {
		guardarUsuario("ven-vendedor2@test.com", "Clave123", "VENDEDOR", true);
		abrirCajaPara("ven-vendedor2@test.com");
		String token = obtenerToken("ven-vendedor2@test.com", "Clave123");
		guardarComprobante("BOLETA", "B001", 0L);
		Long idMetodoPago = guardarMetodoPago("Efectivo");
		Long idProducto = guardarProducto("VEN-P002", 3);

		mockMvc.perform(post("/api/ventas").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(venta(idMetodoPago, idProducto, 5, new BigDecimal("1000")))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensaje").exists());

		assertThat(productoRepository.findById(idProducto).orElseThrow().getStock()).isEqualTo(3);
	}

	@Test
	void registrarVentaFacturaSinCliente_responde400() throws Exception {
		guardarUsuario("ven-vendedor3@test.com", "Clave123", "VENDEDOR", true);
		abrirCajaPara("ven-vendedor3@test.com");
		String token = obtenerToken("ven-vendedor3@test.com", "Clave123");
		Long idMetodoPago = guardarMetodoPago("Efectivo");
		Long idProducto = guardarProducto("VEN-P003", 10);

		Map<String, Object> cuerpo = venta(idMetodoPago, idProducto, 1, new BigDecimal("100"));
		cuerpo.put("tipoDocumento", "FACTURA");

		mockMvc.perform(post("/api/ventas").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensaje")
						.value("Para emitir FACTURA debe seleccionar un cliente con RUC (11 digitos)"));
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
}
