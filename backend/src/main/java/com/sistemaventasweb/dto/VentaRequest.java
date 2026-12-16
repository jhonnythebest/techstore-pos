package com.sistemaventasweb.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record VentaRequest(
		Long idCliente,
		@NotNull(message = "El metodo de pago es obligatorio") Long idMetodoPago,
		@NotBlank(message = "El tipo de documento es obligatorio") String tipoDocumento,
		BigDecimal importeRecibido,
		@NotEmpty(message = "Debe agregar al menos un producto") @Valid List<Item> items) {

	public record Item(
			@NotNull(message = "El producto es obligatorio") Long idProducto,
			@NotNull(message = "La cantidad es obligatoria") @Min(value = 1, message = "La cantidad minima es 1") Integer cantidad) {
	}
}
