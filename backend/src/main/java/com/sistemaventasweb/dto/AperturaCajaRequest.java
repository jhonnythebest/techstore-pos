package com.sistemaventasweb.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record AperturaCajaRequest(
		@NotNull(message = "El monto de apertura es obligatorio") @DecimalMin(value = "0.00", message = "El monto no puede ser negativo") BigDecimal montoApertura) {
}
