package com.sistemaventasweb.controller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import com.sistemaventasweb.model.Producto;
import com.sistemaventasweb.repository.CategoriaRepository;
import com.sistemaventasweb.repository.ProductoRepository;

/*
 * CategoriaCrudIntegrationTest (S9) — CRUD REST de categorias con JWT y
 * persistencia en H2 (incluye 409 por descripcion duplicada y categoria con
 * productos activos).
 */
class CategoriaCrudIntegrationTest extends ApiIntegrationTestBase {

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private ProductoRepository productoRepository;

	private Map<String, Object> cuerpo(String descripcion) {
		return Map.of("descripcion", descripcion);
	}

	@Test
	void crudCompleto_sePersisteYDesapareceTrasEliminar() throws Exception {
		String token = obtenerTokenAdmin();

		// POST -> 201 y se guarda en BD
		mockMvc.perform(post("/api/categorias").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo("Categorias Crud"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.idCategoria").isNumber())
				.andExpect(jsonPath("$.descripcion").value("Categorias Crud"))
				.andExpect(jsonPath("$.activo").value(true));
		Long id = categoriaRepository.findByActivoTrue().stream()
				.filter(c -> "Categorias Crud".equals(c.getDescripcion())).findFirst().orElseThrow().getIdCategoria();

		// GET lista: aparece
		mockMvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.descripcion == 'Categorias Crud')]").isNotEmpty());

		// PUT -> 200 y el cambio persiste
		mockMvc.perform(put("/api/categorias/" + id).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo("Categorias Crud EDITADA"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.descripcion").value("Categorias Crud EDITADA"));
		assertThat(categoriaRepository.findById(id).orElseThrow().getDescripcion())
				.isEqualTo("Categorias Crud EDITADA");

		// DELETE -> 204 (logica) y ya no aparece en el listado
		mockMvc.perform(delete("/api/categorias/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());
		assertThat(categoriaRepository.findById(id).orElseThrow().getActivo()).isFalse();
		mockMvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.descripcion == 'Categorias Crud EDITADA')]").isEmpty());
	}

	@Test
	void crearCategoriaDuplicada_responde409() throws Exception {
		String token = obtenerTokenAdmin();

		mockMvc.perform(post("/api/categorias").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo("Categorias Dup"))))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/categorias").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo("categorias dup"))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void eliminarCategoriaConProductosActivos_responde409() throws Exception {
		String token = obtenerTokenAdmin();

		mockMvc.perform(post("/api/categorias").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo("Categorias Con Stock"))))
				.andExpect(status().isCreated());
		Long id = categoriaRepository.findByActivoTrue().stream()
				.filter(c -> "Categorias Con Stock".equals(c.getDescripcion())).findFirst().orElseThrow()
				.getIdCategoria();

		productoRepository.save(Producto.builder().codigo("CAT-PROD-001").nombre("Producto de categoria")
				.precioCompra(new java.math.BigDecimal("10")).precio(new java.math.BigDecimal("20")).stock(3)
				.stockMinimo(1).categoria(categoriaRepository.findById(id).orElseThrow()).activo(true).build());

		mockMvc.perform(delete("/api/categorias/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensaje").value("No se puede eliminar: la categoria tiene productos activos"));
	}

	@Test
	void crearCategoriaSinDescripcion_responde400ConErrores() throws Exception {
		String token = obtenerTokenAdmin();

		mockMvc.perform(post("/api/categorias").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(Map.of("descripcion", ""))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.descripcion").exists());
	}

	@Test
	void obtenerCategoriaInexistente_responde404() throws Exception {
		String token = obtenerTokenAdmin();

		mockMvc.perform(get("/api/categorias/999999").header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensaje").exists());
	}
}
