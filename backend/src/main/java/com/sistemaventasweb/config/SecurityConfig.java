package com.sistemaventasweb.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.sistemaventasweb.security.CustomUserDetailsService;
import com.sistemaventasweb.security.JwtAuthFilter;
import com.sistemaventasweb.security.JwtService;
import com.sistemaventasweb.security.RestAccessDeniedHandler;
import com.sistemaventasweb.security.RestAuthenticationEntryPoint;

import tools.jackson.databind.ObjectMapper;

/*
 * SecurityConfig (S6)
 *
 * - /api/auth/**   -> publico (login)
 * - /api/usuarios/** -> requiere ROLE_ADMINISTRADOR (hasRole("ADMINISTRADOR"))
 * - /api/**        -> requiere token JWT (stateless)
 *
 * Login: AuthenticationManager -> DaoAuthenticationProvider ->
 * CustomUserDetailsService (BD) + BCryptPasswordEncoder.
 * 401/403 devuelven JSON { mensaje } (RestAuthenticationEntryPoint /
 * RestAccessDeniedHandler).
 */
@Configuration
public class SecurityConfig {

	/** Cifrado BCrypt exigido por el enunciado para el campo password. */
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	/** Login contra la BD: CustomUserDetailsService + BCrypt. */
	@Bean
	public AuthenticationProvider authenticationProvider(CustomUserDetailsService customUserDetailsService,
			PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customUserDetailsService);
		provider.setPasswordEncoder(passwordEncoder);
		return provider;
	}

	@Bean
	public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
			CustomUserDetailsService customUserDetailsService, ObjectMapper objectMapper) throws Exception {
		http.csrf(csrf -> csrf.disable())
				.cors(Customizer.withDefaults())
				.formLogin(form -> form.disable())
				.httpBasic(basic -> basic.disable())
				.logout(logout -> logout.disable())
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
						.requestMatchers("/api/auth/**").permitAll()
						.requestMatchers("/actuator/health").permitAll()
						.requestMatchers("/api/usuarios/**").hasRole("ADMINISTRADOR")
						// Matriz de roles: el VENDEDOR consulta el catalogo y opera clientes/POS,
						// pero solo el ADMINISTRADOR escribe productos/categorias y elimina clientes.
						.requestMatchers(HttpMethod.POST, "/api/productos/**", "/api/categorias/**").hasRole("ADMINISTRADOR")
						.requestMatchers(HttpMethod.PUT, "/api/productos/**", "/api/categorias/**").hasRole("ADMINISTRADOR")
						.requestMatchers(HttpMethod.DELETE, "/api/productos/**", "/api/categorias/**", "/api/clientes/**")
						.hasRole("ADMINISTRADOR")
						.requestMatchers("/api/**").authenticated()
						.anyRequest().authenticated())
				.exceptionHandling(e -> e
						.authenticationEntryPoint(new RestAuthenticationEntryPoint(objectMapper))
						.accessDeniedHandler(new RestAccessDeniedHandler(objectMapper)))
				.addFilterBefore(new JwtAuthFilter(jwtService, customUserDetailsService),
						UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource(
			@Value("${app.cors.allowed-origins}") String allowedOrigins) {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOrigins(Arrays.asList(allowedOrigins.split(",")));
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", config);
		return source;
	}
}
