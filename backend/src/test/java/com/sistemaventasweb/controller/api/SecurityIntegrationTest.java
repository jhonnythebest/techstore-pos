package com.sistemaventasweb.controller.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.sistemaventasweb.model.Usuario;

/*
 * SecurityIntegrationTest (S6/S9) — seguridad de la API con JWT:
 * 401 sin token, 401 con token de usuario desactivado, 403 para VENDEDOR en
 * /api/usuarios/**, 200 para ADMINISTRADOR y /api/auth/** publico.
 */
class SecurityIntegrationTest extends ApiIntegrationTestBase {

	@Test
	void peticionSinToken_responde401ConJsonDeError() throws Exception {
		mockMvc.perform(get("/api/categorias"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void peticionConTokenInvalido_responde401ConJsonDeError() throws Exception {
		mockMvc.perform(get("/api/categorias").header("Authorization", "Bearer token-falsificado"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void usuarioDesactivadoConTokenAnterior_responde401() throws Exception {
		guardarUsuario("sec-baja@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("sec-baja@test.com", "Clave123");

		Usuario usuario = usuarioRepository.findByCorreo("sec-baja@test.com").orElseThrow();
		usuario.setActivo(false);
		usuarioRepository.saveAndFlush(usuario);

		mockMvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void vendedorEnUsuarios_responde403ConJsonDeError() throws Exception {
		guardarUsuario("sec-vendedor@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("sec-vendedor@test.com", "Clave123");

		mockMvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void administradorEnUsuarios_responde200() throws Exception {
		guardarUsuario("sec-admin@test.com", "Clave123", "ADMINISTRADOR", true);
		String token = obtenerToken("sec-admin@test.com", "Clave123");

		mockMvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray());
	}

	@Test
	void loginPublico_accesibleSinToken() throws Exception {
		Map<String, Object> cuerpo = new HashMap<>();
		cuerpo.put("correo", "noexiste@test.com");
		cuerpo.put("clave", "x");
		// /api/auth/** es publico: la peticion llega al controlador (401 por credenciales,
		// no porque la ruta este bloqueada por seguridad).
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(cuerpo)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void vendedorNoPuedeEscribirEnProductosNiCategoriasNiEliminarClientes_responde403() throws Exception {
		guardarUsuario("sec-vendedor2@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("sec-vendedor2@test.com", "Clave123");

		Map<String, Object> categoria = new HashMap<>();
		categoria.put("descripcion", "Prohibida " + System.nanoTime());
		mockMvc.perform(post("/api/categorias").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(categoria)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.mensaje").value("No tiene permisos para acceder a este recurso"));

		Map<String, Object> producto = new HashMap<>();
		producto.put("codigo", "PROH-" + System.nanoTime());
		producto.put("nombre", "No permitido");
		producto.put("precioCompra", 10);
		producto.put("precio", 20);
		producto.put("stock", 1);
		producto.put("stockMinimo", 1);
		producto.put("idCategoria", 1);
		mockMvc.perform(post("/api/productos").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(producto)))
				.andExpect(status().isForbidden());
		mockMvc.perform(put("/api/productos/1").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(producto)))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/productos/1").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/categorias/1").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/clientes/1").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void vendedorPuedeConsultarCatalogoYOperarClientesYPuntoDeVenta() throws Exception {
		guardarUsuario("sec-vendedor3@test.com", "Clave123", "VENDEDOR", true);
		String token = obtenerToken("sec-vendedor3@test.com", "Clave123");

		mockMvc.perform(get("/api/productos").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/clientes").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/caja/actual").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		Map<String, Object> cliente = new HashMap<>();
		cliente.put("tipoDocumento", "DNI");
		cliente.put("numeroDocumento", String.valueOf(10000000L + (System.nanoTime() % 89999999L)));
		cliente.put("nombre", "Cliente POS " + System.nanoTime());
		cliente.put("direccion", "Av. Demo 123");
		cliente.put("telefono", "999888777");
		mockMvc.perform(post("/api/clientes").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cliente)))
				.andExpect(status().isCreated());
	}
}
