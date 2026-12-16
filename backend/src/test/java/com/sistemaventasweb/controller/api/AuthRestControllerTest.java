package com.sistemaventasweb.controller.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/*
 * AuthRestControllerTest (S9) — POST /api/auth/login:
 * credenciales BCrypt validas (200 + token + datos), validacion (400 con errores),
 * clave incorrecta / usuario desconocido / usuario inactivo (401).
 */
class AuthRestControllerTest extends ApiIntegrationTestBase {

	private Map<String, Object> login(String correo, String clave) {
		Map<String, Object> cuerpo = new HashMap<>();
		cuerpo.put("correo", correo);
		cuerpo.put("clave", clave);
		return cuerpo;
	}

	@Test
	void loginConCredencialesValidas_devuelveTokenYDatosDelUsuario() throws Exception {
		guardarUsuario("auth-admin@test.com", "Admin123", "ADMINISTRADOR", true);

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(login("auth-admin@test.com", "Admin123"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.tipo").value("Bearer"))
				.andExpect(jsonPath("$.idUsuario").isNumber())
				.andExpect(jsonPath("$.nombres").value("Nombres"))
				.andExpect(jsonPath("$.apellidos").value("Apellidos"))
				.andExpect(jsonPath("$.correo").value("auth-admin@test.com"))
				.andExpect(jsonPath("$.rol").value("ADMINISTRADOR"))
				.andExpect(jsonPath("$.clave").doesNotExist());
	}

	@Test
	void loginConCorreoVacio_responde400ConErroresDeValidacion() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(login("", "Admin123"))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensaje").exists())
				.andExpect(jsonPath("$.errores.correo").exists());
	}

	@Test
	void loginConCorreoInvalido_responde400ConErroresDeValidacion() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(login("no-es-un-correo", "Admin123"))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.correo").exists());
	}

	@Test
	void loginConClaveIncorrecta_responde401() throws Exception {
		guardarUsuario("auth-clave@test.com", "Admin123", "VENDEDOR", true);

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(login("auth-clave@test.com", "OtraClave"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void loginConUsuarioDesconocido_responde401() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(login("desconocido@test.com", "Admin123"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void loginConUsuarioInactivo_responde401() throws Exception {
		guardarUsuario("auth-inactivo@test.com", "Admin123", "VENDEDOR", false);

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(login("auth-inactivo@test.com", "Admin123"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").exists());
	}
}
