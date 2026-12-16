package com.sistemaventasweb.dto.response;

/**
 * Datos de una persona consultada por DNI en RENIEC (via decolecta).
 * Contrato JSON alineado con ReniecPersona en frontend/src/app/core/models.ts.
 */
public record ReniecPersonaResponse(String firstName, String firstLastName, String secondLastName, String fullName,
		String documentNumber) {
}
