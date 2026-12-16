package com.sistemaventasweb.exception;

/**
 * Peticion invalida (400): datos de entrada inconsistentes con las reglas de
 * negocio (no cubiertos por la validacion @Valid).
 */
public class BadRequestException extends RuntimeException {

	public BadRequestException(String mensaje) {
		super(mensaje);
	}
}
