package com.sistemaventasweb.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

/*
 * METODO_PAGO — Catalogo de formas de pago aceptadas por el POS.
 *
 * Es una TABLA CATALOGO (lookup table): no cambia frecuentemente,
 * solo tiene los valores predefinidos. Se usa como referencia
 * por las tablas venta y detalle_cierre_caja.
 *
 * Valores iniciales:
 *   1. Efectivo      — billetes y monedas
 *   2. Tarjeta       — credito o debito
 *   3. Yape          — billetera digital (muy popular en Peru)
 *   4. Plin          — billetera digital de BCP
 *   5. Transferencia — deposito bancario
 *
 * ¿Por que es una tabla separada y no un enum o texto libre?
 * - Con tabla: puedo agregar metodos sin tocar el codigo Java
 * - Con texto libre: el usuario escribiria "efectivo", "Efectivo", "EFECTIVO"
 *   y serian 3 valores distintos (inconsistencia)
 * - Con enum: tendria que recompilar para agregar un metodo nuevo
 */
@Entity
@Table(name = "metodo_pago")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MetodoPago {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long idMetodoPago;

	/** Nombre del metodo: "Efectivo", "Tarjeta", "Yape", "Plin", "Transferencia" */
	@Column(length = 50, unique=true)
	private String descripcion;

	@Column(columnDefinition = "boolean default true")
	@Builder.Default
	private Boolean activo = true;

	@Column(name = "fecha_registro")
	@Builder.Default
	private LocalDateTime fechaRegistro = LocalDateTime.now();
}
