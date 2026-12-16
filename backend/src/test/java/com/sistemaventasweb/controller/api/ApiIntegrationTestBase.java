package com.sistemaventasweb.controller.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.sistemaventasweb.model.Rol;
import com.sistemaventasweb.model.Usuario;
import com.sistemaventasweb.repository.RolRepository;
import com.sistemaventasweb.repository.UsuarioRepository;

import tools.jackson.databind.ObjectMapper;

/**
 * Base comun para los tests de integracion MockMvc (S9): arranque completo de
 * la aplicacion con H2, seeding de usuarios con claves BCrypt reales y login
 * HTTP para obtener tokens JWT.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiIntegrationTestBase {

	private static final String CORREO_ADMIN = "it-admin@test.com";
	private static final String CLAVE_ADMIN = "Admin123";

	@Autowired
	protected MockMvc mockMvc;

	@Autowired
	protected UsuarioRepository usuarioRepository;

	@Autowired
	protected RolRepository rolRepository;

	@Autowired
	protected PasswordEncoder passwordEncoder;

	@Autowired
	protected ObjectMapper objectMapper;

	protected String json(Map<String, Object> cuerpo) {
		return objectMapper.writeValueAsString(cuerpo);
	}

	/** Crea (BCrypt real) el usuario con el rol indicado, idempotente por correo unico. */
	protected Usuario guardarUsuario(String correo, String clave, String rol, boolean activo) {
		Rol rolGuardado = rolRepository.findAll().stream().filter(r -> rol.equals(r.getDescripcion())).findFirst()
				.orElseGet(() -> rolRepository.save(Rol.builder().descripcion(rol).activo(true).build()));
		return usuarioRepository.save(Usuario.builder().nombres("Nombres").apellidos("Apellidos").correo(correo)
				.clave(passwordEncoder.encode(clave)).rol(rolGuardado).activo(activo).build());
	}

	/** POST /api/auth/login y extrae el token JWT de la respuesta. */
	protected String obtenerToken(String correo, String clave) throws Exception {
		Map<String, Object> cuerpo = new HashMap<>();
		cuerpo.put("correo", correo);
		cuerpo.put("clave", clave);
		MvcResult resultado = mockMvc
				.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json(cuerpo)))
				.andExpect(status().isOk()).andReturn();
		return objectMapper.readTree(resultado.getResponse().getContentAsString()).get("token").asString();
	}

	/** Token de un ADMINISTRADOR compartido por todos los tests de integracion. */
	protected String obtenerTokenAdmin() throws Exception {
		if (usuarioRepository.findByCorreo(CORREO_ADMIN).isEmpty()) {
			guardarUsuario(CORREO_ADMIN, CLAVE_ADMIN, "ADMINISTRADOR", true);
		}
		return obtenerToken(CORREO_ADMIN, CLAVE_ADMIN);
	}
}
