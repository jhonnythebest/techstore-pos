package com.sistemaventasweb.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UsuarioRequest(
		@NotBlank(message = "Los nombres son obligatorios") String nombres,
		@NotBlank(message = "Los apellidos son obligatorios") String apellidos,
		@NotBlank(message = "El correo es obligatorio") @Email(message = "Correo invalido") String correo,
		String clave,
		@NotNull(message = "El rol es obligatorio") Long idRol) {
}
