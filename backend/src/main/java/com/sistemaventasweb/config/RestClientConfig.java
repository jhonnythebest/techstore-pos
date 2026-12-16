package com.sistemaventasweb.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Builder de RestClient para el consumo de servicios externos (RENIEC via
 * decolecta), siguiendo el patron visto en semana2. Boot 4 no autoconfigura
 * el bean con el starter webmvc, por eso se declara aqui con timeouts de
 * conexion (5s) y lectura (10s). Los @Service que lo usan solo agregan
 * baseUrl y headers, sin tocar la factory (asi los tests pueden inyectar su
 * propio builder con MockRestServiceServer).
 */
@Configuration
public class RestClientConfig {

	@Bean
	public RestClient.Builder restClientBuilder() {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(5_000);
		factory.setReadTimeout(10_000);
		return RestClient.builder().requestFactory(factory);
	}
}
