package com.sistemaventasweb.exception;

/**
 * Conflicto de negocio (409): duplicados, reglas de integridad o conflictos
 * de concurrencia (bloqueo optimista).
 */
public class BusinessConflictException extends RuntimeException {

	public BusinessConflictException(String mensaje) {
		super(mensaje);
	}
}
