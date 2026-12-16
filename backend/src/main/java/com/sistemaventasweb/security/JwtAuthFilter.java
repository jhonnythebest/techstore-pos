package com.sistemaventasweb.security;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/*
 * JwtAuthFilter — Lee el header "Authorization: Bearer <token>" y autentica
 * la peticion.
 *
 * S6: en CADA peticion con token valido se recarga el usuario desde la BD via
 * CustomUserDetailsService, de modo que un usuario desactivado o eliminado no
 * puede seguir usando un JWT emitido antes de su baja. Ademas se verifica la
 * firma y la expiracion con JwtService.isTokenValid.
 *
 * Se registra en SecurityConfig (no es @Component a proposito).
 */
public class JwtAuthFilter extends OncePerRequestFilter {

	private final JwtService jwtService;
	private final CustomUserDetailsService userDetailsService;

	public JwtAuthFilter(JwtService jwtService, CustomUserDetailsService userDetailsService) {
		this.jwtService = jwtService;
		this.userDetailsService = userDetailsService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {

		String header = request.getHeader("Authorization");

		if (header != null && header.startsWith("Bearer ")) {
			String token = header.substring(7);
			jwtService.extraerCorreo(token).ifPresent(correo -> autenticar(token, correo));
		}

		chain.doFilter(request, response);
	}

	private void autenticar(String token, String correo) {
		try {
			UserDetails userDetails = userDetailsService.loadUserByUsername(correo);
			if (userDetails.isEnabled() && jwtService.isTokenValid(token, userDetails)
					&& SecurityContextHolder.getContext().getAuthentication() == null) {
				UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
						userDetails, null, userDetails.getAuthorities());
				SecurityContextHolder.getContext().setAuthentication(auth);
			}
		} catch (JwtException | UsernameNotFoundException e) {
			// Token invalido/expirado o usuario eliminado: la peticion sigue sin
			// autenticar y Security respondera 401.
			SecurityContextHolder.clearContext();
		}
	}
}
