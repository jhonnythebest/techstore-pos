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

import com.sistemaventasweb.model.Rol;
import com.sistemaventasweb.repository.UsuarioRepository;

/*
 * UsuarioCrudIntegrationTest (S9) — CRUD REST de usuarios con JWT (solo
 * ADMINISTRADOR, S6): 201 con clave BCrypt nunca expuesta en el JSON (S5),
 * roles anidados y 403 para VENDEDOR.
 */
class UsuarioCrudIntegrationTest extends ApiIntegrationTestBase {

	@Autowired
	private UsuarioRepository usuarioRepository;

	private Map<String, Object> cuerpo(String correo, String clave, Long idRol) {
		Map<String, Object> cuerpo = new HashMap<>();
		cuerpo.put("nombres", "Usuario");
		cuerpo.put("apellidos", "De Prueba");
		cuerpo.put("correo", correo);
		if (clave != null) {
			cuerpo.put("clave", clave);
		}
		cuerpo.put("idRol", idRol);
		return cuerpo;
	}

	private Long idRol(String descripcion) {
		Rol rol = rolRepository.findAll().stream().filter(r -> descripcion.equals(r.getDescripcion())).findFirst()
				.orElseGet(() -> rolRepository.save(Rol.builder().descripcion(descripcion).activo(true).build()));
		return rol.getIdRol();
	}

	@Test
	void crudCompleto_sePersisteYDesapareceTrasEliminar() throws Exception {
		String token = obtenerTokenAdmin();
		Long idRolVendedor = idRol("VENDEDOR");
		String correo = "usu-crud@test.com";

		// POST -> 201; la clave se guarda cifrada con BCrypt y nunca viaja en el JSON
		mockMvc.perform(post("/api/usuarios").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo(correo, "Clave123", idRolVendedor))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.idUsuario").isNumber())
				.andExpect(jsonPath("$.correo").value(correo))
				.andExpect(jsonPath("$.nombres").value("Usuario"))
				.andExpect(jsonPath("$.rol.descripcion").value("VENDEDOR"))
				.andExpect(jsonPath("$.activo").value(true))
				.andExpect(jsonPath("$.clave").doesNotExist());
		Long id = usuarioRepository.findByCorreo(correo).orElseThrow().getIdUsuario();
		assertThat(usuarioRepository.findById(id).orElseThrow().getClave()).startsWith("$2");
		assertThat(passwordEncoder.matches("Clave123", usuarioRepository.findById(id).orElseThrow().getClave()))
				.isTrue();

		// GET lista: aparece
		mockMvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.correo == '" + correo + "')]").isNotEmpty());

		// PUT -> 200 (sin clave: no se re-cifra) y el cambio persiste
		Map<String, Object> editado = cuerpo(correo, null, idRolVendedor);
		editado.put("nombres", "Usuario EDITADO");
		mockMvc.perform(put("/api/usuarios/" + id).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(editado)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombres").value("Usuario EDITADO"))
				.andExpect(jsonPath("$.clave").doesNotExist());
		assertThat(usuarioRepository.findById(id).orElseThrow().getNombres()).isEqualTo("Usuario EDITADO");

		// DELETE -> 204 (logica): queda inactivo en BD y ya no se obtiene por id
		mockMvc.perform(delete("/api/usuarios/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());
		assertThat(usuarioRepository.findById(id).orElseThrow().getActivo()).isFalse();
		mockMvc.perform(get("/api/usuarios/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void crearUsuarioConCorreoDuplicado_responde409() throws Exception {
		String token = obtenerTokenAdmin();
		Long idRol = idRol("VENDEDOR");

		mockMvc.perform(post("/api/usuarios").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(cuerpo("usu-dup@test.com", "Clave123", idRol))))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/usuarios").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(cuerpo("usu-dup@test.com", "Otra123", idRol))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void crearUsuarioSinClave_responde400() throws Exception {
		String token = obtenerTokenAdmin();
		Long idRol = idRol("VENDEDOR");

		mockMvc.perform(post("/api/usuarios").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(json(cuerpo("usu-sinclave@test.com", "", idRol))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensaje").value("La clave es obligatoria"));
	}

	@Test
	void crearUsuarioSinToken_responde401() throws Exception {
		mockMvc.perform(get("/api/usuarios"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensaje").exists());
	}

	@Test
	void vendedorNoPuedeCrearUsuarios_responde403() throws Exception {
		guardarUsuario("usu-vendedor@test.com", "Clave123", "VENDEDOR", true);
		String tokenVendedor = obtenerToken("usu-vendedor@test.com", "Clave123");

		mockMvc.perform(post("/api/usuarios").header("Authorization", "Bearer " + tokenVendedor)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json(cuerpo("usu-hack@test.com", "Clave123", idRol("VENDEDOR")))))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.mensaje").exists());
		assertThat(usuarioRepository.findByCorreo("usu-hack@test.com")).isEmpty();
	}

	@Test
	void administradorNoPuedeDesactivarSuPropioUsuario_responde400() throws Exception {
		guardarUsuario("usu-selfadmin@test.com", "Clave123", "ADMINISTRADOR", true);
		String token = obtenerToken("usu-selfadmin@test.com", "Clave123");
		Long id = usuarioRepository.findByCorreo("usu-selfadmin@test.com").orElseThrow().getIdUsuario();

		mockMvc.perform(delete("/api/usuarios/" + id).header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensaje").value("No puedes desactivar tu propio usuario"));
	}

	@Test
	void listarRoles_devuelveLosRoles() throws Exception {
		String token = obtenerTokenAdmin();
		idRol("VENDEDOR");

		mockMvc.perform(get("/api/usuarios/roles").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$[?(@.descripcion == 'VENDEDOR')]").isNotEmpty());
	}

	@Test
	void obtenerUsuarioInexistente_responde404() throws Exception {
		String token = obtenerTokenAdmin();

		mockMvc.perform(get("/api/usuarios/999999").header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensaje").exists());
	}
}
