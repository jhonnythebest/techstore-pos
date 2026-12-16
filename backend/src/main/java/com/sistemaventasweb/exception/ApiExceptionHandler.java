package com.sistemaventasweb.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/*
 * ApiExceptionHandler (S7) — convierte TODO error de la API REST en JSON
 * uniforme: { "mensaje": "...", "errores": { campo: "..." } }.
 *
 * 400 validacion / bad request, 401 autenticacion, 403 acceso denegado,
 * 404 recurso o ruta no encontrada, 409 conflicto / integridad / bloqueo
 * optimista y 500 generico.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException ex) {
		Map<String, String> errores = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors().forEach(e -> errores.putIfAbsent(e.getField(), e.getDefaultMessage()));
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("mensaje", "Hay campos con datos inválidos");
		body.put("errores", errores);
		return ResponseEntity.badRequest().body(body);
	}

	@ExceptionHandler({ BadRequestException.class, IllegalArgumentException.class })
	public ResponseEntity<Map<String, Object>> solicitudInvalida(Exception ex) {
		String mensaje = ex.getMessage() != null ? ex.getMessage() : "Peticion invalida";
		return ResponseEntity.badRequest().body(mensaje(mensaje));
	}

	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
	public ResponseEntity<Map<String, Object>> cuerpoInvalido(Exception ex) {
		return ResponseEntity.badRequest().body(mensaje("El cuerpo o un parámetro de la petición es inválido"));
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<Map<String, Object>> autenticacion(AuthenticationException ex) {
		String mensaje = ex instanceof DisabledException ? "El usuario está desactivado"
				: "Correo o clave incorrectos";
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(mensaje(mensaje));
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<Map<String, Object>> accesoDenegado(AccessDeniedException ex) {
		String mensaje = ex.getMessage() != null && !ex.getMessage().isBlank() ? ex.getMessage()
				: "No tiene permisos para acceder a este recurso";
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(mensaje(mensaje));
	}

	@ExceptionHandler({ ResourceNotFoundException.class, NoResourceFoundException.class })
	public ResponseEntity<Map<String, Object>> noEncontrado(Exception ex) {
		String mensaje = ex instanceof ResourceNotFoundException ? ex.getMessage() : "La ruta solicitada no existe";
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(mensaje(mensaje));
	}

	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<Map<String, Object>> estado(ResponseStatusException ex) {
		return ResponseEntity.status(ex.getStatusCode()).body(mensaje(ex.getReason()));
	}

	@ExceptionHandler({ BusinessConflictException.class, DataIntegrityViolationException.class,
			ObjectOptimisticLockingFailureException.class })
	public ResponseEntity<Map<String, Object>> conflicto(Exception ex) {
		String mensaje = ex instanceof BusinessConflictException && ex.getMessage() != null ? ex.getMessage()
				: "No se pudo guardar: el registro entra en conflicto con otro existente";
		return ResponseEntity.status(HttpStatus.CONFLICT).body(mensaje(mensaje));
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<Map<String, Object>> parametroFaltante(MissingServletRequestParameterException ex) {
		return ResponseEntity.badRequest()
				.body(mensaje("Falta el parametro obligatorio: " + ex.getParameterName()));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, Object>> generico(Exception ex) {
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(mensaje("Error interno del servidor"));
	}

	private Map<String, Object> mensaje(String texto) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("mensaje", texto != null ? texto : "Ocurrio un error inesperado");
		return body;
	}
}
