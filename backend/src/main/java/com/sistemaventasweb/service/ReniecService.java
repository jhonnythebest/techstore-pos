package com.sistemaventasweb.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.sistemaventasweb.dto.response.ReniecPersonaResponse;
import com.sistemaventasweb.exception.BadRequestException;
import com.sistemaventasweb.exception.ResourceNotFoundException;

/**
 * Proxy REST sobre api.decolecta.com (RENIEC), siguiendo el patron de consumo
 * de servicios externos con RestClient visto en semana2. El token de decolecta
 * vive solo en el backend (variable de entorno RENIEC_API_TOKEN): nunca llega
 * al bundle de Angular.
 */
@Service
public class ReniecService implements IReniecService {

	private static final String DNI_REGEX = "\\d{8}";

	private final RestClient restClient;

	/**
	 * El builder llega ya configurado con timeouts (RestClientConfig). Aqui solo
	 * se agregan la URL del servicio y el header Authorization con el token.
	 */
	public ReniecService(RestClient.Builder builder,
			@Value("${reniec.api.url}") String url,
			@Value("${reniec.api.token}") String token) {
		this.restClient = builder
				.baseUrl(url)
				.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.build();
	}

	@Override
	public ReniecPersonaResponse consultarDni(String numero) {
		String dni = numero == null ? "" : numero.trim();
		if (!dni.matches(DNI_REGEX)) {
			throw new BadRequestException("El DNI debe tener exactamente 8 digitos numericos");
		}

		ReniecDniApi r = ejecutarConsulta(dni);
		if (r == null || r.documentNumber() == null || r.documentNumber().isBlank()) {
			throw new ResourceNotFoundException("DNI no encontrado en RENIEC");
		}
		return new ReniecPersonaResponse(r.firstName(), r.firstLastName(), r.secondLastName(), r.fullName(),
				r.documentNumber());
	}

	private ReniecDniApi ejecutarConsulta(String dni) {
		try {
			return restClient.get()
					.uri(uriBuilder -> uriBuilder.queryParam("numero", dni).build())
					.retrieve()
					.body(ReniecDniApi.class);
		}
		catch (RestClientResponseException e) {
			int status = e.getStatusCode().value();
			if (status == 400 || status == 404) {
				throw new ResourceNotFoundException("DNI no encontrado en RENIEC");
			}
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"RENIEC rechazo la consulta (revise el token de decolecta)");
		}
		catch (RestClientException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "RENIEC no disponible en este momento");
		}
	}

	/** Estructura exacta que responde decolecta (snake_case). */
	@JsonIgnoreProperties(ignoreUnknown = true)
	record ReniecDniApi(
			@JsonProperty("first_name") String firstName,
			@JsonProperty("first_last_name") String firstLastName,
			@JsonProperty("second_last_name") String secondLastName,
			@JsonProperty("full_name") String fullName,
			@JsonProperty("document_number") String documentNumber) {
	}
}
