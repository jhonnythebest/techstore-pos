package com.sistemaventasweb.controller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import com.sistemaventasweb.repository.ClienteRepository;

/*
 * ClienteCrudIntegrationTest (S9) — CRUD REST de clientes con JWT y
 * persistencia en H2 (409 por documento duplicado, 400 por validacion).
 */
class ClienteCrudIntegrationTest extends ApiIntegrationTestBase {

	@Autowired
	private ClienteRepository clienteRepository;

	private Map<String, Object> cuerpo(String documento, String nombre) {
		Map<String, Object> cuerpo = new HashMap<>();
		cuerpo.put("tipoDocumento", "DNI");
		cuerpo.put("numeroDocumento", documento);
		cuerpo.put("nombre", nombre);
		cuerpo.put("direccion", "Av. Prueba 123");
		cuerpo.put("telefono", "987654321");
		cuerpo.put("email", null);
		return cuerpo;
	}

	@Test
	void crudCompleto_sePersisteYDesapareceTrasEliminar() throws Exception {
		String token = obtenerTokenAdmin();
		String documento = "11111111";

		// POST -> 201 y se guarda en BD
		mockMvc.perform(post("/api/clientes").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo(documento, "Cliente Crud"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.idCliente").isNumber())
				.andExpect(jsonPath("$.numeroDocumento").value(documento))
				.andExpect(jsonPath("$.nombre").value("Cliente Crud"))
				.andExpect(jsonPath("$.tipoDocumento").value("DNI"))
				.andExpect(jsonPath("$.activo").value(true));
		Long id = clienteRepository.findByNumeroDocumento(documento).orElseThrow().getIdCliente();

		// GET lista: aparece
		mockMvc.perform(get("/api/clientes").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.numeroDocumento == '" + documento + "')]").isNotEmpty());

		// GET por id
		mockMvc.perform(get("/api/clientes/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Cliente Crud"));

		// PUT -> 200 y el cambio persiste
		mockMvc.perform(put("/api/clientes/" + id).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo(documento, "Cliente Crud EDITADO"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Cliente Crud EDITADO"));
		assertThat(clienteRepository.findById(id).orElseThrow().getNombre()).isEqualTo("Cliente Crud EDITADO");

		// DELETE -> 204 (logica) y ya no aparece en el listado
		mockMvc.perform(delete("/api/clientes/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());
		assertThat(clienteRepository.findById(id).orElseThrow().getActivo()).isFalse();
		mockMvc.perform(get("/api/clientes").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.numeroDocumento == '" + documento + "')]").isEmpty());
	}

	@Test
	void crearClienteConDocumentoDuplicado_responde409() throws Exception {
		String token = obtenerTokenAdmin();

		mockMvc.perform(post("/api/clientes").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo("22222222", "Cliente Original"))))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/clientes").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo("22222222", "Cliente Duplicado"))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void crearClienteConTipoDocumentoInvalido_responde400ConErrores() throws Exception {
		String token = obtenerTokenAdmin();
		Map<String, Object> cuerpo = cuerpo("33333333", "Cliente Invalido");
		cuerpo.put("tipoDocumento", "PASAPORTE");

		mockMvc.perform(post("/api/clientes").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.tipoDocumento").exists());
	}

	@Test
	void obtenerClienteInexistente_responde404() throws Exception {
		String token = obtenerTokenAdmin();

		mockMvc.perform(get("/api/clientes/999999").header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensaje").exists());
	}
}
