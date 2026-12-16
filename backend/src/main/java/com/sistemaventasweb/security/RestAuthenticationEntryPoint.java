package com.sistemaventasweb.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

/**
 * AuthenticationEntryPoint JSON (S6/S7): peticiones sin token o con token
 * invalido responden 401 con { "mensaje": "..." } en vez de cuerpo vacio.
 */
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

	public static final String MENSAJE = "Debe iniciar sesion para acceder a este recurso";

	private final ObjectMapper objectMapper;

	public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException {
		escribirJson(response, HttpStatus.UNAUTHORIZED, MENSAJE);
	}

	private void escribirJson(HttpServletResponse response, HttpStatus estado, String mensaje) throws IOException {
		response.setStatus(estado.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write(objectMapper.writeValueAsString(Map.of("mensaje", mensaje)));
	}
}
