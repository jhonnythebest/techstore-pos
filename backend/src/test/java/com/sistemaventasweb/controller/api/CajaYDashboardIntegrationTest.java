package com.sistemaventasweb.controller.api;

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
import org.springframework.test.web.servlet.MvcResult;

import com.sistemaventasweb.model.Categoria;
import com.sistemaventasweb.model.ComprobanteNumero;
import com.sistemaventasweb.model.MetodoPago;
import com.sistemaventasweb.model.Producto;
import com.sistemaventasweb.repository.CategoriaRepository;
import com.sistemaventasweb.repository.ComprobanteNumeroRepository;
import com.sistemaventasweb.repository.MetodoPagoRepository;
import com.sistemaventasweb.repository.ProductoRepository;

/*
 * CajaYDashboardIntegrationTest (S5/S9) — contrato JSON de /api/caja/* y
 * /api/dashboard segun models.ts: { abierta, cierre, detalles,
 * desgloseMetodos } y todos los campos de DashboardResumen.
 */
class CajaYDashboardIntegrationTest extends ApiIntegrationTestBase {

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private ProductoRepository productoRepository;

	@Autowired
	private MetodoPagoRepository metodoPagoRepository;

	@Autowired
	private ComprobanteNumeroRepository comprobanteNumeroRepository;

	private String bearer(String token) {
		return "Bearer " + token;
	}

	private void guardarComprobante() {
		if (comprobanteNumeroRepository.findAll().stream().noneMatch(c -> "BOLETA".equals(c.getTipoDocumento()))) {
			comprobanteNumeroRepository.save(ComprobanteNumero.builder().tipoDocumento("BOLETA").serie("B001")
					.ultimoNumero(0L).build());
		}
	}

	private Map<String, Object> ventaBoleta(Long idMetodoPago, Long idProducto) {
		Map<String, Object> item = new HashMap<>();
		item.put("idProducto", idProducto);
		item.put("cantidad", 2);

		Map<String, Object> cuerpo = new HashMap<>();
		cuerpo.put("idCliente", null);
		cuerpo.put("idMetodoPago", idMetodoPago);
		cuerpo.put("tipoDocumento", "BOLETA");
		cuerpo.put("importeRecibido", 500);
		cuerpo.put("items", List.of(item));
		return cuerpo;
	}

	@Test
	void cicloCaja_abrirVenderCerrarConDesglose() throws Exception {
		guardarUsuario("caja-cajero@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("caja-cajero@test.com", "Clave123");

		// Sin caja abierta
		mockMvc.perform(get("/api/caja/actual").header("Authorization", bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.abierta").value(false));

		// Abrir caja -> 201
		MvcResult apertura = mockMvc
				.perform(post("/api/caja/abrir").header("Authorization", bearer(token))
						.contentType(MediaType.APPLICATION_JSON).content("{\"montoApertura\":100}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.idCierre").isNumber())
				.andExpect(jsonPath("$.usuario.correo").value("caja-cajero@test.com"))
				.andExpect(jsonPath("$.montoApertura").value(100))
				.andExpect(jsonPath("$.estado").value("ABIERTO"))
				.andExpect(jsonPath("$.detalles").isArray())
				.andReturn();
		long idCierre = objectMapper.readTree(apertura.getResponse().getContentAsString()).get("idCierre").asLong();

		// Estado actual: turno abierto sin ventas todavia
		mockMvc.perform(get("/api/caja/actual").header("Authorization", bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.abierta").value(true))
				.andExpect(jsonPath("$.cierre.idCierre").value((int) idCierre))
				.andExpect(jsonPath("$.cierre.estado").value("ABIERTO"))
				.andExpect(jsonPath("$.totalVentasTurno").value(0))
				.andExpect(jsonPath("$.montoEsperadoActual").value(100));

		// Venta en efectivo durante el turno (2 x 100 = 200)
		guardarComprobante();
		Long idMetodoPago = metodoPagoRepository
				.save(MetodoPago.builder().descripcion("Efectivo Caja " + System.nanoTime()).activo(true).build())
				.getIdMetodoPago();
		Categoria categoria = categoriaRepository
				.save(Categoria.builder().descripcion("Integracion Caja " + System.nanoTime()).activo(true).build());
		Long idProducto = productoRepository
				.save(Producto.builder().codigo("CAJA-" + System.nanoTime()).nombre("Producto caja")
						.precioCompra(new BigDecimal("80")).precio(new BigDecimal("100")).stock(5).stockMinimo(1)
						.categoria(categoria).activo(true).build())
				.getIdProducto();

		mockMvc.perform(post("/api/ventas").header("Authorization", bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json(ventaBoleta(idMetodoPago, idProducto))))
				.andExpect(status().isCreated());

		// Estado actual con la venta del turno
		mockMvc.perform(get("/api/caja/actual").header("Authorization", bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.abierta").value(true))
				.andExpect(jsonPath("$.totalVentasTurno").value(1))
				.andExpect(jsonPath("$.montoVentasTurno").value(200))
				.andExpect(jsonPath("$.montoEsperadoActual").value(300))
				.andExpect(jsonPath("$.desgloseMetodos[0].metodo").exists())
				.andExpect(jsonPath("$.desgloseMetodos[0].cantidad").value(1))
				.andExpect(jsonPath("$.desgloseMetodos[0].monto").value(200));

		// Cerrar caja: arqueo con desglose por metodo de pago
		Map<String, Object> cierre = new HashMap<>();
		cierre.put("montoReal", 290);
		cierre.put("observaciones", "faltante de S/ 10");
		mockMvc.perform(post("/api/caja/" + idCierre + "/cerrar").header("Authorization", bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json(cierre)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.idCierre").value((int) idCierre))
				.andExpect(jsonPath("$.estado").value("CERRADO"))
				.andExpect(jsonPath("$.totalVentas").value(1))
				.andExpect(jsonPath("$.montoEsperado").value(300))
				.andExpect(jsonPath("$.montoReal").value(290))
				.andExpect(jsonPath("$.diferencia").value(-10))
				.andExpect(jsonPath("$.observaciones").value("faltante de S/ 10"))
				.andExpect(jsonPath("$.detalles").isArray())
				.andExpect(jsonPath("$.detalles[0].idDetalleCierre").isNumber())
				.andExpect(jsonPath("$.detalles[0].metodoPago.idMetodoPago").value(idMetodoPago.intValue()))
				.andExpect(jsonPath("$.detalles[0].cantidadVentas").value(1));

		// Tras cerrar, el usuario ya no tiene caja abierta
		mockMvc.perform(get("/api/caja/actual").header("Authorization", bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.abierta").value(false));

		// Cerrar dos veces la misma caja -> 409
		mockMvc.perform(post("/api/caja/" + idCierre + "/cerrar").header("Authorization", bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content(json(cierre)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensaje").value("Esta caja ya fue cerrada"));

		// La caja cerrada aparece en el listado historico
		mockMvc.perform(get("/api/caja").header("Authorization", bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.idCierre == " + idCierre + ")]").isNotEmpty());
	}

	@Test
	void abrirCajaCuandoYaHayUnaAbierta_responde409() throws Exception {
		guardarUsuario("caja-duplicado@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("caja-duplicado@test.com", "Clave123");

		mockMvc.perform(post("/api/caja/abrir").header("Authorization", bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoApertura\":50}"))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/caja/abrir").header("Authorization", bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoApertura\":50}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensaje")
						.value("Ya tiene una caja abierta. Debe cerrarla antes de abrir una nueva."));
	}

	@Test
	void dashboard_resumenDevuelveTodosLosIndicadores() throws Exception {
		String token = obtenerTokenAdmin();

		mockMvc.perform(get("/api/dashboard").header("Authorization", bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalCategorias").isNumber())
				.andExpect(jsonPath("$.totalProductos").isNumber())
				.andExpect(jsonPath("$.totalClientes").isNumber())
				.andExpect(jsonPath("$.valorInventario").isNumber())
				.andExpect(jsonPath("$.ventasHoy").isNumber())
				.andExpect(jsonPath("$.ventasMes").isNumber())
				.andExpect(jsonPath("$.totalVentas").isNumber())
				.andExpect(jsonPath("$.totalProductosVendidos").isNumber())
				.andExpect(jsonPath("$.productosStockBajo").isArray())
				.andExpect(jsonPath("$.ventasRecientes").isArray())
				.andExpect(jsonPath("$.topProductos").isArray())
				.andExpect(jsonPath("$.ventasPorDia.labels").isArray())
				.andExpect(jsonPath("$.ventasPorDia.datos").isArray());
	}

	@Test
	void caja_actual_y_cierre_solo_cuentan_ventas_del_propio_turno() throws Exception {
		// Dos cajeros con su caja abierta a la vez: las ventas de B no deben
		// sumarse en la caja de A aunque ocurran dentro del mismo rango de tiempo.
		guardarUsuario("caja-aislada-a@test.com", "Clave123", "VENDEDOR", true);
		guardarUsuario("caja-aislada-b@test.com", "Clave123", "VENDEDOR", true);
		String tokenA = obtenerToken("caja-aislada-a@test.com", "Clave123");
		String tokenB = obtenerToken("caja-aislada-b@test.com", "Clave123");
		guardarComprobante();

		MvcResult aperturaA = mockMvc.perform(post("/api/caja/abrir").header("Authorization", bearer(tokenA))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoApertura\":100}"))
				.andExpect(status().isCreated()).andReturn();
		long idCierreA = objectMapper.readTree(aperturaA.getResponse().getContentAsString()).get("idCierre").asLong();
		mockMvc.perform(post("/api/caja/abrir").header("Authorization", bearer(tokenB))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoApertura\":100}"))
				.andExpect(status().isCreated());

		Long idMetodoPago = metodoPagoRepository.findAll().stream()
				.filter(m -> "Efectivo".equals(m.getDescripcion())).findFirst()
				.orElseGet(() -> metodoPagoRepository.save(
						MetodoPago.builder().descripcion("Efectivo").activo(true).build()))
				.getIdMetodoPago();
		Categoria categoria = categoriaRepository
				.save(Categoria.builder().descripcion("Integracion Aislamiento " + System.nanoTime()).activo(true).build());
		Long idProducto = productoRepository
				.save(Producto.builder().codigo("AISL-" + System.nanoTime()).nombre("Producto aislamiento")
						.precioCompra(new BigDecimal("80")).precio(new BigDecimal("100")).stock(5).stockMinimo(1)
						.categoria(categoria).activo(true).build())
				.getIdProducto();

		// B vende 2 x 100 = 200 mientras la caja de A tambien esta abierta
		mockMvc.perform(post("/api/ventas").header("Authorization", bearer(tokenB))
				.contentType(MediaType.APPLICATION_JSON).content(json(ventaBoleta(idMetodoPago, idProducto))))
				.andExpect(status().isCreated());

		// La caja de A no debe contagiarse: 0 ventas, esperado = apertura
		mockMvc.perform(get("/api/caja/actual").header("Authorization", bearer(tokenA)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.abierta").value(true))
				.andExpect(jsonPath("$.totalVentasTurno").value(0))
				.andExpect(jsonPath("$.montoEsperadoActual").value(100));

		// Al cerrar A: arqueo sin ventas
		mockMvc.perform(post("/api/caja/" + idCierreA + "/cerrar").header("Authorization", bearer(tokenA))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoReal\":100,\"observaciones\":\"sin ventas\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("CERRADO"))
				.andExpect(jsonPath("$.totalVentas").value(0))
				.andExpect(jsonPath("$.montoEsperado").value(100))
				.andExpect(jsonPath("$.diferencia").value(0));

		// La caja de B si tiene su venta
		mvcPerformCajaB(tokenB);
	}

	private void mvcPerformCajaB(String tokenB) throws Exception {
		mockMvc.perform(get("/api/caja/actual").header("Authorization", bearer(tokenB)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalVentasTurno").value(1))
				.andExpect(jsonPath("$.montoVentasTurno").value(200))
				.andExpect(jsonPath("$.montoEsperadoActual").value(300));
	}

	@Test
	void cajero_no_puede_cerrar_la_caja_de_otro_usuario() throws Exception {
		guardarUsuario("caja-duena@test.com", "Clave123", "VENDEDOR", true);
		guardarUsuario("caja-intruso@test.com", "Clave123", "VENDEDOR", true);
		String tokenDuena = obtenerToken("caja-duena@test.com", "Clave123");
		String tokenIntruso = obtenerToken("caja-intruso@test.com", "Clave123");

		MvcResult apertura = mockMvc.perform(post("/api/caja/abrir").header("Authorization", bearer(tokenDuena))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoApertura\":100}"))
				.andExpect(status().isCreated()).andReturn();
		long idCierre = objectMapper.readTree(apertura.getResponse().getContentAsString()).get("idCierre").asLong();

		mockMvc.perform(post("/api/caja/" + idCierre + "/cerrar").header("Authorization", bearer(tokenIntruso))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoReal\":100}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.mensaje").value("No puede cerrar la caja de otro usuario"));

		// La caja sigue abierta y la duena si puede cerrarla
		mockMvc.perform(get("/api/caja/actual").header("Authorization", bearer(tokenDuena)))
				.andExpect(status().isOk()).andExpect(jsonPath("$.abierta").value(true));
		mockMvc.perform(post("/api/caja/" + idCierre + "/cerrar").header("Authorization", bearer(tokenDuena))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoReal\":100}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CERRADO"));
	}

	@Test
	void administrador_puede_cerrar_la_caja_de_otro_usuario() throws Exception {
		guardarUsuario("caja-admin-cerro@test.com", "Clave123", "VENDEDOR", true);
		String tokenV = obtenerToken("caja-admin-cerro@test.com", "Clave123");
		MvcResult apertura = mockMvc.perform(post("/api/caja/abrir").header("Authorization", bearer(tokenV))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoApertura\":50}"))
				.andExpect(status().isCreated()).andReturn();
		long idCierre = objectMapper.readTree(apertura.getResponse().getContentAsString()).get("idCierre").asLong();

		mockMvc.perform(post("/api/caja/" + idCierre + "/cerrar").header("Authorization", bearer(obtenerTokenAdmin()))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"montoReal\":50,\"observaciones\":\"cierre administrativo\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("CERRADO"));
	}

	@Test
	void vendedor_ve_solo_sus_propios_cierres_en_el_historial() throws Exception {
		guardarUsuario("caja-hist-propia@test.com", "Clave123", "VENDEDOR", true);
		guardarUsuario("caja-hist-otra@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("caja-hist-propia@test.com", "Clave123");
		String tokenOtra = obtenerToken("caja-hist-otra@test.com", "Clave123");
		mockMvc.perform(post("/api/caja/abrir").header("Authorization", bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoApertura\":10}"))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/api/caja/abrir").header("Authorization", bearer(tokenOtra))
				.contentType(MediaType.APPLICATION_JSON).content("{\"montoApertura\":20}"))
				.andExpect(status().isCreated());

		// El vendedor ve solo su propio turno (aunque exista el de otro cajero)
		mockMvc.perform(get("/api/caja").header("Authorization", bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].usuario.correo").value("caja-hist-propia@test.com"));

		// El administrador ve el historial completo (ambos turnos)
		mockMvc.perform(get("/api/caja").header("Authorization", bearer(obtenerTokenAdmin())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
				.andExpect(jsonPath("$[?(@.usuario.correo == 'caja-hist-propia@test.com')]").isNotEmpty())
				.andExpect(jsonPath("$[?(@.usuario.correo == 'caja-hist-otra@test.com')]").isNotEmpty());
	}

	@Test
	void metodosPago_devuelveCatalogoActivo() throws Exception {
		String token = obtenerTokenAdmin();
		metodoPagoRepository.save(MetodoPago.builder().descripcion("Yape Integracion " + System.nanoTime())
				.activo(true).build());

		mockMvc.perform(get("/api/metodos-pago").header("Authorization", bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$[0].idMetodoPago").isNumber())
				.andExpect(jsonPath("$[0].descripcion").exists())
				.andExpect(jsonPath("$[0].activo").exists());
	}
}
