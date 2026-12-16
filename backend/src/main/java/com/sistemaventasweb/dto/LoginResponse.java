package com.sistemaventasweb.dto;

public record LoginResponse(String token, String tipo, Long idUsuario, String nombres, String apellidos, String correo,
		String rol) {
}
