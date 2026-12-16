package com.sistemaventasweb.controller.api;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sistemaventasweb.dto.LoginRequest;
import com.sistemaventasweb.dto.LoginResponse;
import com.sistemaventasweb.model.Usuario;
import com.sistemaventasweb.security.JwtService;
import com.sistemaventasweb.service.IAuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/*
 * Servicio web REST de login.
 * POST /api/auth/login  { "correo": "...", "clave": "..." }  ->  { token, usuario... }
 *
 * S4: delega en IAuthService (el AuthenticationManager con CustomUserDetailsService
 * + BCrypt resuelve la validacion de credenciales).
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthRestController {

	private final IAuthService authService;
	private final JwtService jwtService;

	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		Usuario usuario = authService.autenticar(request.correo(), request.clave());

		String rol = usuario.getRol() != null ? usuario.getRol().getDescripcion() : null;
		return new LoginResponse(jwtService.generarToken(usuario), "Bearer", usuario.getIdUsuario(),
				usuario.getNombres(), usuario.getApellidos(), usuario.getCorreo(), rol);
	}
}
