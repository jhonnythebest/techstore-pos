package com.sistemaventasweb.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.sistemaventasweb.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/**
 * CustomUserDetailsService (S6) — carga el usuario desde la BD (el enunciado
 * exige usuario y password en Base de Datos con BCryptPasswordEncoder).
 *
 * Activa el soft-delete: si el usuario no existe o tiene activo = false, el
 * AuthenticationManager (login) y el JwtAuthFilter (cada peticion con Bearer)
 * lo rechazan.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

	private final UsuarioRepository usuarioRepository;

	@Override
	public UserDetails loadUserByUsername(String correo) {
		return usuarioRepository.findByCorreo(correo)
				.map(UsuarioPrincipal::from)
				.orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + correo));
	}
}
