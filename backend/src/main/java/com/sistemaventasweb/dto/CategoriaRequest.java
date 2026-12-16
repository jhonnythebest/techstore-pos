package com.sistemaventasweb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(
		@NotBlank(message = "La descripción es obligatoria") @Size(max = 100, message = "Máximo 100 caracteres") String descripcion) {
}
