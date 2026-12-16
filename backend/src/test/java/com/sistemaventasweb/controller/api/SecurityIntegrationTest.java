package com.sistemaventasweb.controller.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
}
