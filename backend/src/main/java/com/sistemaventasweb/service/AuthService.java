package com.sistemaventasweb.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.sistemaventasweb.model.Usuario;
import com.sistemaventasweb.security.UsuarioPrincipal;

import lombok.RequiredArgsConstructor;

/*
 * AuthService (S6) — valida correo y clave contra la BD usando el
 * AuthenticationManager estandar de Spring Security:
 * DaoAuthenticationProvider + CustomUserDetailsService + BCryptPasswordEncoder.
 *
 * La BD es 100% BCrypt ($2a$...): no existe (ni se admite) el antiguo
 * fallback SHA-256.
 */
@Service
@RequiredArgsConstructor
public class AuthService implements IAuthService {

	private final AuthenticationManager authenticationManager;

	@Override
	public Usuario autenticar(String correo, String clave) {
		Authentication autenticacion = authenticationManager
				.authenticate(new UsernamePasswordAuthenticationToken(correo, clave));
		return ((UsuarioPrincipal) autenticacion.getPrincipal()).getUsuario();
	}
}
