package com.sistemaventasweb.controller.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.sistemaventasweb.dto.response.ReniecPersonaResponse;
import com.sistemaventasweb.exception.ApiExceptionHandler;
import com.sistemaventasweb.exception.BadRequestException;
import com.sistemaventasweb.exception.ResourceNotFoundException;
import com.sistemaventasweb.service.IReniecService;

/** Contrato del endpoint GET /api/reniec/dni (errores JSON uniformes). */
class ReniecRestControllerTest {

	private MockMvc mockMvc;
	private IReniecService reniecService;

	@BeforeEach
	void preparar() {
		reniecService = Mockito.mock(IReniecService.class);
		mockMvc = MockMvcBuilders.standaloneSetup(new ReniecRestController(reniecService))
				.setControllerAdvice(new ApiExceptionHandler())
				.build();
	}

	@Test
	void dni_devuelveLosDatosDeLaPersona() throws Exception {
		when(reniecService.consultarDni("46027897")).thenReturn(new ReniecPersonaResponse("ROXANA KARINA", "DELGADO",
				"HUAMANI", "DELGADO HUAMANI ROXANA KARINA", "46027897"));

		mockMvc.perform(get("/api/reniec/dni").param("numero", "46027897"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.firstName").value("ROXANA KARINA"))
				.andExpect(jsonPath("$.firstLastName").value("DELGADO"))
				.andExpect(jsonPath("$.secondLastName").value("HUAMANI"))
				.andExpect(jsonPath("$.fullName").value("DELGADO HUAMANI ROXANA KARINA"))
				.andExpect(jsonPath("$.documentNumber").value("46027897"));
	}

	@Test
	void dniInvalido_lanza400ConMensaje() throws Exception {
		when(reniecService.consultarDni("abc"))
				.thenThrow(new BadRequestException("El DNI debe tener exactamente 8 dígitos numéricos"));

		mockMvc.perform(get("/api/reniec/dni").param("numero", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensaje").value("El DNI debe tener exactamente 8 dígitos numéricos"));
	}

	@Test
	void dniNoEncontrado_lanza404ConMensaje() throws Exception {
		when(reniecService.consultarDni("11111111")).thenThrow(new ResourceNotFoundException("DNI no encontrado en RENIEC"));

		mockMvc.perform(get("/api/reniec/dni").param("numero", "11111111"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensaje").value("DNI no encontrado en RENIEC"));
	}

	@Test
	void numeroFaltante_lanza400() throws Exception {
		mockMvc.perform(get("/api/reniec/dni")).andExpect(status().isBadRequest());
	}
}
