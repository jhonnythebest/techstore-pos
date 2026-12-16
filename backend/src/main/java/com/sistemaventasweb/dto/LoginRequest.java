package com.sistemaventasweb.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
		@NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no tiene un formato valido") @Size(max = 60) String correo,
		@NotBlank(message = "La clave es obligatoria") @Size(max = 100) String clave) {
}
