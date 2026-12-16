package com.sistemaventasweb.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import com.sistemaventasweb.model.Usuario;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/*
 * JwtService — Genera y valida los tokens JWT que Angular envia en cada peticion.
 */
@Component
public class JwtService {

	private final SecretKey key;
	private final long expirationMs;

	public JwtService(@Value("${jwt.secret}") String secret,
			@Value("${jwt.expiration-ms}") long expirationMs) {
		this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
		this.expirationMs = expirationMs;
	}

	public String generarToken(Usuario usuario) {
		Date ahora = new Date();
		String rol = usuario.getRol() != null ? usuario.getRol().getDescripcion() : "USUARIO";
		return Jwts.builder()
				.subject(usuario.getCorreo())
				.claim("rol", rol)
				.issuedAt(ahora)
				.expiration(new Date(ahora.getTime() + expirationMs))
				.signWith(key)
				.compact();
	}

	/** Devuelve los claims si el token es valido y no ha expirado. */
	public Optional<Claims> validar(String token) {
		try {
			return Optional.of(Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload());
		} catch (JwtException | IllegalArgumentException e) {
			return Optional.empty();
		}
	}

	/** Devuelve el correo (subject) si el token es valido y no ha expirado. */
	public Optional<String> extraerCorreo(String token) {
		return validar(token).map(Claims::getSubject);
	}

	/** Valida firma, expiracion y que el token pertenezca al usuario cargado. */
	public boolean isTokenValid(String token, UserDetails userDetails) {
		return validar(token)
				.filter(claims -> claims.getSubject().equals(userDetails.getUsername()))
				.isPresent();
	}
}
