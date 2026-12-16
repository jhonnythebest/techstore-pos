package com.sistemaventasweb.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
		@NotBlank(message = "El tipo de documento es obligatorio") @Pattern(regexp = "DNI|RUC|CE", message = "Debe ser DNI, RUC o CE") String tipoDocumento,
		@NotBlank(message = "El número de documento es obligatorio") @Size(max = 50) String numeroDocumento,
		@NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String nombre,
		@Size(max = 100) String direccion,
		@Size(max = 50) String telefono,
		@Email(message = "El email no tiene un formato válido") @Size(max = 100) String email) {
}
