package com.sistemaventasweb.service;

import com.sistemaventasweb.dto.response.ReniecPersonaResponse;

/** Consulta de datos personales en RENIEC (proxy sobre api.decolecta.com). */
public interface IReniecService {

	ReniecPersonaResponse consultarDni(String numero);
}
