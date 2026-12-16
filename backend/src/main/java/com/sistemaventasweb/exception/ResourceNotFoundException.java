package com.sistemaventasweb.exception;

/**
 * Recurso no encontrado (404): el identificador no existe o fue eliminado
 * logicamente.
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String mensaje) {
		super(mensaje);
	}
}
