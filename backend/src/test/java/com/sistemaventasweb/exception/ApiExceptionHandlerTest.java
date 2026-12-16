package com.sistemaventasweb.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/*
 * ApiExceptionHandlerTest (S7) — cada familia de excepciones produce el
 * codigo HTTP y el JSON { mensaje, errores? } esperado.
 */
class ApiExceptionHandlerTest {

	private final ApiExceptionHandler handler = new ApiExceptionHandler();

	private void ejemplo(String correo) {
		// metodo de soporte para armar el MethodParameter del test de validacion
	}

	static class Solicitud {
		private String correo;

		public String getCorreo() {
			return correo;
		}

		public void setCorreo(String correo) {
			this.correo = correo;
		}
	}

	@Test
	void validacion_responde400ConMensajeYErroresPorCampo() throws Exception {
		Method metodo = ApiExceptionHandlerTest.class.getDeclaredMethod("ejemplo", String.class);
		MethodParameter parametro = new MethodParameter(metodo, 0);
		BindingResult resultado = new BeanPropertyBindingResult(new Solicitud(), "request");
		resultado.rejectValue("correo", "NotBlank", "El correo es obligatorio");

		var respuesta = handler.validacion(new MethodArgumentNotValidException(parametro, resultado));

		assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(respuesta.getBody()).containsEntry("mensaje", "Hay campos con datos inválidos");
		@SuppressWarnings("unchecked")
		java.util.Map<String, String> errores = (java.util.Map<String, String>) respuesta.getBody().get("errores");
		assertThat(errores).containsEntry("correo", "El correo es obligatorio");
	}

	@Test
	void badRequest_responde400ConElMensaje() {
		assertThat(handler.solicitudInvalida(new IllegalArgumentException("El valor no es valido")).getStatusCode())
				.isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(handler.solicitudInvalida(new BadRequestException("Método de pago inválido")).getBody())
				.containsEntry("mensaje", "Método de pago inválido");
	}

	@Test
	void autenticacion_responde401() {
		assertThat(handler.autenticacion(new BadCredentialsException("Bad credentials")).getStatusCode())
				.isEqualTo(HttpStatus.UNAUTHORIZED);
		assertThat(handler.autenticacion(new BadCredentialsException("Bad credentials")).getBody())
				.containsEntry("mensaje", "Correo o clave incorrectos");
		assertThat(handler.autenticacion(new DisabledException("inactivo")).getBody())
				.containsEntry("mensaje", "El usuario está desactivado");
	}

	@Test
	void accesoDenegado_responde403() {
		assertThat(handler.accesoDenegado(new AccessDeniedException("denegado")).getStatusCode())
				.isEqualTo(HttpStatus.FORBIDDEN);
		// Si la excepcion trae un motivo especifico se respeta; si viene vacio se usa el mensaje generico.
		assertThat(handler.accesoDenegado(new AccessDeniedException("denegado")).getBody())
				.containsEntry("mensaje", "denegado");
		assertThat(handler.accesoDenegado(new AccessDeniedException(" ")).getBody())
				.containsEntry("mensaje", "No tiene permisos para acceder a este recurso");
	}

	@Test
	void noEncontrado_responde404() {
		assertThat(handler.noEncontrado(new ResourceNotFoundException("Producto no encontrado")).getStatusCode())
				.isEqualTo(HttpStatus.NOT_FOUND);
		assertThat(handler.noEncontrado(new ResourceNotFoundException("Producto no encontrado")).getBody())
				.containsEntry("mensaje", "Producto no encontrado");
		assertThat(handler.noEncontrado(new NoResourceFoundException(HttpMethod.GET, "/api/x", "x")).getBody())
				.containsEntry("mensaje", "La ruta solicitada no existe");
	}

	@Test
	void responseStatus_respetaElEstadoExacto() {
		ResponseStatusException ex = new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "regla propia");

		assertThat(handler.estado(ex).getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
		assertThat(handler.estado(ex).getBody()).containsEntry("mensaje", "regla propia");
	}

	@Test
	void conflictos_responden409() {
		assertThat(handler.conflicto(new BusinessConflictException("Ya existe un producto con ese código"))
				.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
		assertThat(handler.conflicto(new BusinessConflictException("Ya existe un producto con ese código")).getBody())
				.containsEntry("mensaje", "Ya existe un producto con ese código");

		assertThat(handler.conflicto(new DataIntegrityViolationException("unique")).getStatusCode())
				.isEqualTo(HttpStatus.CONFLICT);
		assertThat(handler.conflicto(new DataIntegrityViolationException("unique")).getBody())
				.containsEntry("mensaje", "No se pudo guardar: el registro entra en conflicto con otro existente");

		assertThat(handler.conflicto(new ObjectOptimisticLockingFailureException(Object.class, 1L)).getStatusCode())
				.isEqualTo(HttpStatus.CONFLICT);
	}

	@Test
	void generico_responde500SinFiltrarElMensajeTecnico() {
		assertThat(handler.generico(new RuntimeException("detalles internos")).getStatusCode())
				.isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
		assertThat(handler.generico(new RuntimeException("detalles internos")).getBody())
				.containsEntry("mensaje", "Error interno del servidor");
	}
}
