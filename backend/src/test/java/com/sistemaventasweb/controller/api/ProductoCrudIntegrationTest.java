package com.sistemaventasweb.controller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import com.sistemaventasweb.model.Categoria;
import com.sistemaventasweb.model.Producto;
import com.sistemaventasweb.repository.CategoriaRepository;
import com.sistemaventasweb.repository.ProductoRepository;

/*
 * ProductoCrudIntegrationTest (S9) — CRUD REST completo de productos con JWT,
 * persistencia real en H2 y el endpoint paginado GET /api/productos/page (S7).
 */
class ProductoCrudIntegrationTest extends ApiIntegrationTestBase {

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private ProductoRepository productoRepository;

	private Map<String, Object> cuerpoProducto(String codigo, String nombre, Long idCategoria) {
		Map<String, Object> cuerpo = new HashMap<>();
		cuerpo.put("codigo", codigo);
		cuerpo.put("nombre", nombre);
		cuerpo.put("descripcion", "Producto de integracion");
		cuerpo.put("precioCompra", 80);
		cuerpo.put("precio", 100);
		cuerpo.put("stock", 5);
		cuerpo.put("stockMinimo", 2);
		cuerpo.put("idCategoria", idCategoria);
		return cuerpo;
	}

	private Categoria guardarCategoria(String descripcion) {
		return categoriaRepository.save(Categoria.builder().descripcion(descripcion).activo(true).build());
	}

	private Producto guardarProducto(String codigo, Categoria categoria) {
		return productoRepository.save(Producto.builder().codigo(codigo).nombre("Producto " + codigo)
				.descripcion("Paginacion").precioCompra(new BigDecimal("80")).precio(new BigDecimal("100"))
				.stock(5).stockMinimo(2).categoria(categoria).activo(true).build());
	}

	@Test
	void crudCompleto_sePersisteYDesapareceTrasEliminar() throws Exception {
		String token = obtenerTokenAdmin();
		Long idCategoria = guardarCategoria("Integracion Productos").getIdCategoria();
		String codigo = "PROD-CRUD-001";

		// POST -> 201 y se guarda en BD
		MvcResult creado = mockMvc
				.perform(post("/api/productos").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(cuerpoProducto(codigo, "Mouse prueba", idCategoria))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.idProducto").isNumber())
				.andExpect(jsonPath("$.codigo").value(codigo))
				.andExpect(jsonPath("$.nombre").value("Mouse prueba"))
				.andExpect(jsonPath("$.precio").isNumber())
				.andExpect(jsonPath("$.activo").value(true))
				.andExpect(jsonPath("$.categoria.idCategoria").value(idCategoria))
				.andExpect(jsonPath("$.categoria.descripcion").value("Integracion Productos"))
				.andReturn();
		long id = objectMapper.readTree(creado.getResponse().getContentAsString()).get("idProducto").asLong();
		assertThat(productoRepository.findById(id).orElseThrow().getCodigo()).isEqualTo(codigo);

		// GET lista: aparece
		mockMvc.perform(get("/api/productos").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.codigo == '" + codigo + "')]").isNotEmpty());

		// GET por id
		mockMvc.perform(get("/api/productos/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.codigo").value(codigo))
				.andExpect(jsonPath("$.categoria.descripcion").value("Integracion Productos"));

		// PUT -> 200 y el cambio persiste
		mockMvc.perform(put("/api/productos/" + id).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(cuerpoProducto(codigo, "Mouse prueba EDITADO", idCategoria))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Mouse prueba EDITADO"));
		assertThat(productoRepository.findById(id).orElseThrow().getNombre()).isEqualTo("Mouse prueba EDITADO");

		// DELETE -> 204 (eliminacion logica) y ya no aparece en el listado
		mockMvc.perform(delete("/api/productos/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());
		assertThat(productoRepository.findById(id).orElseThrow().getActivo()).isFalse();
		mockMvc.perform(get("/api/productos/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensaje").exists());
		mockMvc.perform(get("/api/productos").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.codigo == '" + codigo + "')]").isEmpty());
	}

	@Test
	void paginacion_productosPageDevuelveContenidoYPaginas() throws Exception {
		String token = obtenerTokenAdmin();
		Categoria categoria = guardarCategoria("Integracion Paginacion");
		for (String codigo : new String[] { "PAGE-001", "PAGE-002", "PAGE-003" }) {
			guardarProducto(codigo, categoria);
		}

		mockMvc.perform(get("/api/productos/page?page=0&size=2").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isArray())
				.andExpect(jsonPath("$.content[0].codigo").exists())
				.andExpect(jsonPath("$.number").value(0))
				.andExpect(jsonPath("$.totalElements").isNumber());

		mockMvc.perform(get("/api/productos/page?page=1&size=2").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.number").value(1));
	}

	@Test
	void paginacion_conFiltroQ_buscaPorCodigoONombre() throws Exception {
		String token = obtenerTokenAdmin();
		Categoria categoria = guardarCategoria("Integracion Busqueda " + System.nanoTime());
		guardarProducto("BUSC-ALPHA", categoria);
		guardarProducto("BUSC-BETA", categoria);

		mockMvc.perform(get("/api/productos/page?page=0&size=10&q=BUSC-ALPHA")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].codigo").value("BUSC-ALPHA"))
				.andExpect(jsonPath("$.totalElements").value(1));

		mockMvc.perform(get("/api/productos/page?page=0&size=10&q=beta").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].codigo").value("BUSC-BETA"));
	}

	@Test
	void listarProductosSinToken_responde401() throws Exception {
		mockMvc.perform(get("/api/productos"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void crearProductoConDatosInvalidos_responde400ConErrores() throws Exception {
		String token = obtenerTokenAdmin();
		Map<String, Object> cuerpo = new HashMap<>();
		cuerpo.put("codigo", "PROD-INVALIDO");
		cuerpo.put("precio", 100);
		cuerpo.put("stock", 5);

		mockMvc.perform(post("/api/productos").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.nombre").exists())
				.andExpect(jsonPath("$.errores.idCategoria").exists());
	}

	@Test
	void crearProductoConCodigoDuplicado_responde409() throws Exception {
		String token = obtenerTokenAdmin();
		Long idCategoria = guardarCategoria("Integracion Duplicado").getIdCategoria();

		mockMvc.perform(post("/api/productos").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(cuerpoProducto("PROD-DUP-001", "Producto original", idCategoria))))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/productos").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(cuerpoProducto("PROD-DUP-001", "Producto duplicado", idCategoria))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void crearProductoConCategoriaInexistente_responde400() throws Exception {
		String token = obtenerTokenAdmin();

		mockMvc.perform(post("/api/productos").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(cuerpoProducto("PROD-SINCAT-001", "Sin categoria", 999999L))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensaje").value("La categoría no existe"));
	}

	@Test
	void obtenerProductoInexistente_responde404() throws Exception {
		String token = obtenerTokenAdmin();

		mockMvc.perform(get("/api/productos/999999").header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensaje").exists());
	}
}
