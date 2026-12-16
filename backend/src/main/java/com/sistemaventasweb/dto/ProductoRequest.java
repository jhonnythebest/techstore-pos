package com.sistemaventasweb.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductoRequest(
		@NotBlank(message = "El codigo es obligatorio") @Size(max = 100) String codigo,
		@NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String nombre,
		@Size(max = 200, message = "Maximo 200 caracteres") String descripcion,
		@NotNull(message = "El precio de compra es obligatorio") @DecimalMin(value = "0.00", message = "No puede ser negativo") BigDecimal precioCompra,
		@NotNull(message = "El precio de venta es obligatorio") @DecimalMin(value = "0.01", message = "Debe ser mayor a 0") BigDecimal precio,
		@NotNull(message = "El stock es obligatorio") @Min(value = 0, message = "No puede ser negativo") Integer stock,
		@NotNull(message = "El stock minimo es obligatorio") @Min(value = 0, message = "No puede ser negativo") Integer stockMinimo,
		@NotNull(message = "La categoria es obligatoria") Long idCategoria) {
}
