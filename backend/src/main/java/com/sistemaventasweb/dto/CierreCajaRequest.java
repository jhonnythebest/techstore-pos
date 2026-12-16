package com.sistemaventasweb.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record CierreCajaRequest(
		@NotNull(message = "El monto real contado es obligatorio") @DecimalMin(value = "0.00", message = "El monto no puede ser negativo") BigDecimal montoReal,
		String observaciones) {
}
