package com.sistemaventasweb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(
		@NotBlank(message = "La descripcion es obligatoria") @Size(max = 100, message = "Maximo 100 caracteres") String descripcion) {
}
