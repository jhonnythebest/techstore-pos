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
