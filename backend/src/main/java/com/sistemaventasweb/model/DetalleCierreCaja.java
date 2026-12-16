package com.sistemaventasweb.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

/*
 * DETALLE_CIERRE_CAJA — Desglose del arqueo por metodo de pago.
 *
 * Cuando el cajero cierra la caja, no solo ve el total general,
 * sino cuanto se esperaba y cuanto se conto para CADA metodo.
 *
 * Ejemplo de un cierre:
 *   Metodo       | Esperado | Real    | Diferencia | Ventas
 *   -------------|----------|---------|------------|-------
 *   Efectivo     | S/ 500   | S/ 498  | S/ -2      | 5
 *   Tarjeta      | S/ 300   | S/ 300  | S/  0      | 3
 *   Yape         | S/ 200   | S/ 205  | S/ +5      | 4
 *   Transferenc. | S/ 100   | S/ 100  | S/  0      | 1
 *
 * Esto permite identificar EXACTAMENTE donde hubo discrepancias.
 * En el ejemplo: el faltante de S/ 2 fue en efectivo, no en Yape.
 */
@Entity
@Table(name = "detalle_cierre_caja")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class DetalleCierreCaja {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long idDetalleCierre;

	/** El cierre de caja al que pertenece este desglose */
	@ManyToOne
	@JoinColumn(name = "id_cierre")
	@JsonIgnore
	private CierreCaja cierreCaja;

	/** El metodo de pago de este renglon (Efectivo, Tarjeta, Yape, etc.) */
	@ManyToOne
	@JoinColumn(name = "id_metodo_pago")
	private MetodoPago metodoPago;

	/** Cuanto dice el sistema que deberia haber para este metodo */
	@Column(name = "monto_esperado", precision = 18, scale = 2)
	@Builder.Default
	private BigDecimal montoEsperado = BigDecimal.ZERO;

	/** Cuanto conto el cajero fisicamente para este metodo */
	@Column(name = "monto_real", precision = 18, scale = 2)
	@Builder.Default
	private BigDecimal montoReal = BigDecimal.ZERO;

	/** Cuantas ventas se hicieron con este metodo durante el turno */
	@Column(name = "cantidad_ventas")
	@Builder.Default
	private Integer cantidadVentas = 0;

	@Column(name = "fecha_registro")
	@Builder.Default
	private LocalDateTime fechaRegistro = LocalDateTime.now();
}


