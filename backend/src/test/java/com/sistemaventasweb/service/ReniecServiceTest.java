package com.sistemaventasweb.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import com.sistemaventasweb.dto.response.ReniecPersonaResponse;
import com.sistemaventasweb.exception.BadRequestException;
import com.sistemaventasweb.exception.ResourceNotFoundException;

/** Pruebas del proxy RENIEC: mapeo del contrato decolecta y errores tipificados. */
class ReniecServiceTest {

	private ReniecService reniecService;
	private MockRestServiceServer server;

	@BeforeEach
	void preparar() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		reniecService = new ReniecService(builder, "https://api.decolecta.com/v1/reniec/dni", "token-demo");
	}

	@Test
	void consultaDni_mapeaLosDatosDeReniec() {
		server.expect(requestTo("https://api.decolecta.com/v1/reniec/dni?numero=46027897"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header("Authorization", "Bearer token-demo"))
				.andRespond(withSuccess("""
						{"first_name":"ROXANA KARINA","first_last_name":"DELGADO","second_last_name":"HUAMANI",
						 "full_name":"DELGADO HUAMANI ROXANA KARINA","document_number":"46027897"}
						""", MediaType.APPLICATION_JSON));

		ReniecPersonaResponse r = reniecService.consultarDni("46027897");

		assertThat(r.firstName()).isEqualTo("ROXANA KARINA");
		assertThat(r.firstLastName()).isEqualTo("DELGADO");
		assertThat(r.secondLastName()).isEqualTo("HUAMANI");
		assertThat(r.fullName()).isEqualTo("DELGADO HUAMANI ROXANA KARINA");
		assertThat(r.documentNumber()).isEqualTo("46027897");
		server.verify();
	}

	@Test
	void dniConFormatoInvalido_lanzaBadRequestSinLlamarReniec() {
		assertThatThrownBy(() -> reniecService.consultarDni("abc123"))
				.isInstanceOf(BadRequestException.class)
				.hasMessageContaining("8 digitos");
		assertThatThrownBy(() -> reniecService.consultarDni("12345"))
				.isInstanceOf(BadRequestException.class);
		server.verify();
	}

	@Test
	void dniNoEncontrado_lanzaNotFound() {
		server.expect(requestTo("https://api.decolecta.com/v1/reniec/dni?numero=11111111"))
				.andRespond(withBadRequest().body("{\"error\":\"Invalid request\"}").contentType(MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> reniecService.consultarDni("11111111"))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("no encontrado");
	}

	@Test
	void reniecRechazaPorToken_lanzaBadGateway() {
		server.expect(requestTo("https://api.decolecta.com/v1/reniec/dni?numero=46027897"))
				.andRespond(withStatus(HttpStatusCode.valueOf(401)));

		assertThatThrownBy(() -> reniecService.consultarDni("46027897")).satisfies(e -> {
			assertThat(e).isInstanceOf(ResponseStatusException.class);
			assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
		});
	}

	@Test
	void reniecCaido_lanzaBadGateway() {
		server.expect(requestTo("https://api.decolecta.com/v1/reniec/dni?numero=46027897"))
				.andRespond(withServerError());

		assertThatThrownBy(() -> reniecService.consultarDni("46027897")).satisfies(e -> {
			assertThat(e).isInstanceOf(ResponseStatusException.class);
			assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
		});
	}
}
