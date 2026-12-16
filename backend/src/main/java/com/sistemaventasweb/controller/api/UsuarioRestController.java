package com.sistemaventasweb.controller.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sistemaventasweb.dto.UsuarioRequest;
import com.sistemaventasweb.dto.response.RolResponse;
import com.sistemaventasweb.dto.response.UsuarioResponse;
import com.sistemaventasweb.service.IUsuarioService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/*
 * UsuarioRestController (S4/S5/S6) — delega exclusivamente en IUsuarioService
 * y responde UsuarioResponse (nunca la entidad ni la clave). Toda la ruta
 * /api/usuarios/** exige hasRole("ADMINISTRADOR") en SecurityConfig.
 */
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioRestController {

	private final IUsuarioService usuarioService;

	@GetMapping
	public List<UsuarioResponse> listar() {
		return usuarioService.listar();
	}

	@GetMapping("/roles")
	public List<RolResponse> listarRoles() {
		return usuarioService.listarRoles();
	}

	@GetMapping("/{id}")
	public UsuarioResponse obtener(@PathVariable Long id) {
		return usuarioService.obtenerPorId(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest request) {
		return usuarioService.crear(request);
	}

	@PutMapping("/{id}")
	public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest request) {
		return usuarioService.actualizar(id, request);
	}

	/** Desactivacion logica (activo = false); no puedes darte de baja a ti mismo. */
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void desactivar(@PathVariable Long id, Authentication authentication) {
		usuarioService.desactivar(id, authentication.getName());
	}
}
