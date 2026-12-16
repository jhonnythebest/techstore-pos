package com.sistemaventasweb.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.sistemaventasweb.model.Usuario;
import com.sistemaventasweb.repository.UsuarioRepository;
import com.sistemaventasweb.security.CustomUserDetailsService;

/*
 * AuthServiceTest (S9) — autenticacion pura BCrypt a traves del
 * AuthenticationManager real (DaoAuthenticationProvider +
 * CustomUserDetailsService): login valido, clave incorrecta, usuario
 * desconocido, usuario inactivo y sin fallback SHA-256.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	private UsuarioRepository usuarioRepository;

	private final PasswordEncoder encoder = new BCryptPasswordEncoder();
	private AuthService authService;

	@BeforeEach
	void preparar() {
		// Stack real de Spring Security con BCrypt y el repositorio simulado
		CustomUserDetailsService userDetailsService = new CustomUserDetailsService(usuarioRepository);
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
		provider.setPasswordEncoder(encoder);
		AuthenticationManager authenticationManager = new ProviderManager(provider);
		authService = new AuthService(authenticationManager);
	}

	private Usuario usuarioConClave(String clave, Boolean activo) {
		return Usuario.builder().correo("admin@techstore.com").clave(encoder.encode(clave)).activo(activo).build();
	}

	@Test
	void loginConClaveBCryptCorrecta_devuelveElUsuario() {
		when(usuarioRepository.findByCorreo("admin@techstore.com"))
				.thenReturn(Optional.of(usuarioConClave("admin123", true)));

		Usuario usuario = authService.autenticar("admin@techstore.com", "admin123");

		assertThat(usuario.getCorreo()).isEqualTo("admin@techstore.com");
		assertThat(usuario.getClave()).startsWith("$2");
	}

	@Test
	void loginConClaveIncorrecta_lanzaBadCredentials() {
		when(usuarioRepository.findByCorreo("admin@techstore.com"))
				.thenReturn(Optional.of(usuarioConClave("admin123", true)));

		assertThatThrownBy(() -> authService.autenticar("admin@techstore.com", "otra"))
				.isInstanceOf(BadCredentialsException.class);
	}

	@Test
	void loginConUsuarioInexistente_lanzaBadCredentials() {
		when(usuarioRepository.findByCorreo("nadie@techstore.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> authService.autenticar("nadie@techstore.com", "x"))
				.isInstanceOf(BadCredentialsException.class);
	}

	@Test
	void loginConUsuarioInactivo_lanzaDisabled() {
		when(usuarioRepository.findByCorreo("baja@techstore.com"))
				.thenReturn(Optional.of(usuarioConClave("admin123", false)));

		assertThatThrownBy(() -> authService.autenticar("baja@techstore.com", "admin123"))
				.isInstanceOf(DisabledException.class);
	}

	@Test
	void claveAntiguaSha256_esRechazadaSinFallback() throws Exception {
		// La BD es 100% BCrypt (S3): un hash SHA-256 ya no es una clave valida
		String sha = HexFormat.of()
				.formatHex(MessageDigest.getInstance("SHA-256").digest("admin123".getBytes(StandardCharsets.UTF_8)));
		when(usuarioRepository.findByCorreo("admin@techstore.com"))
				.thenReturn(Optional.of(Usuario.builder().correo("admin@techstore.com").clave(sha).activo(true).build()));

		assertThatThrownBy(() -> authService.autenticar("admin@techstore.com", "admin123"))
				.isInstanceOf(BadCredentialsException.class);
		verify(usuarioRepository, never()).save(any());
	}

	@Test
	void loginExitoso_noVuelveAGuardarLaClave() {
		when(usuarioRepository.findByCorreo("admin@techstore.com"))
				.thenReturn(Optional.of(usuarioConClave("admin123", true)));

		authService.autenticar("admin@techstore.com", "admin123");

		verify(usuarioRepository, never()).save(any());
	}
}
