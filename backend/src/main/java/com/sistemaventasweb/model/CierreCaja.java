package com.sistemaventasweb.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

/*
 * CIERRE_CAJA — Arqueo de caja (cuadre del turno).
 *
 * En un POS real, al inicio del turno el cajero abre la caja con un
 * "cambio inicial" (ej: S/ 100 en monedas para dar vueltos).
 * Durante el turno, va cobrando ventas. Al final del turno, cuenta
 * cuanto dinero hay fisicamente y lo compara con lo que el sistema
 * calcula que deberia haber.
 *
 * FLUJO:
 *   1. ABRIR CAJA: el cajero ingresa el monto de apertura (ej: S/ 100)
 *   2. DURANTE EL TURNO: realiza ventas normalmente
 *   3. CERRAR CAJA: el sistema calcula:
 *        montoEsperado = apertura + totalVentas
 *      El cajero cuenta el dinero fisicamente:
 *        montoReal = lo que conto
 *      Diferencia:
 *        positivo = SOBRANTE (hay mas de lo esperado)
 *        negativo = FALTANTE (hay menos de lo esperado)
 *
 * ESTADOS:
 *   ABIERTO -> turno en curso, se pueden hacer ventas
 *   CERRADO -> turno finalizado, ya no se pueden agregar ventas
 */
@Entity
@Table(name = "cierre_caja")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class CierreCaja {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long idCierre;

	/** El cajero que abrio y cerro la caja */
	@ManyToOne
	@JoinColumn(name = "id_usuario")
	private Usuario usuario;

	/** Cuandose abrio la caja (inicio del turno) */
	@Column(name = "fecha_apertura")
	private LocalDateTime fechaApertura;

	/** Cuandose cerro la caja (fin del turno). Null si aun esta abierta. */
	@Column(name = "fecha_cierre")
	private LocalDateTime fechaCierre;

	/** Cambio inicial: dinero con el que se inicio el turno (para dar vueltos) */
	@Column(name = "monto_apertura", precision = 18, scale = 2)
	@Builder.Default
	private BigDecimal montoApertura = BigDecimal.ZERO;

	/**
	 * Lo que el sistema CALCULA que deberia haber en caja.
	 * Formula: montoEsperado = montoApertura + sumatoria de ventas del turno
	 */
	@Column(name = "monto_esperado", precision = 18, scale = 2)
	@Builder.Default
	private BigDecimal montoEsperado = BigDecimal.ZERO;

	/** Lo que el cajero CONTO fisicamente al cerrar la caja */
	@Column(name = "monto_real", precision = 18, scale = 2)
	@Builder.Default
	private BigDecimal montoReal = BigDecimal.ZERO;

	/**
	 * Diferencia = montoReal - montoEsperado
	 *   positivo = S/ 5.00  -> SOBRANTE (sobran 5 soles)
	 *   negativo = S/ -3.00 -> FALTANTE (faltan 3 soles)
	 *   cero     = S/ 0.00  -> CUADRE PERFECTO
	 */
	@Column(precision = 18, scale = 2)
	@Builder.Default
	private BigDecimal diferencia = BigDecimal.ZERO;

	/** Cuantas ventas se hicieron durante este turno */
	@Column(name = "total_ventas")
	@Builder.Default
	private Integer totalVentas = 0;

	/** Notas opcionales del cajero (ej: "faltante por devolucion no registrada") */
	@Column(length = 300)
	private String observaciones;

	/** Estado: "ABIERTO" (turno activo) o "CERRADO" (turno finalizado) */
	@Column(length = 20)
	@Builder.Default
	private String estado = "ABIERTO";

	/**
	 * Desglose por metodo de pago.
	 * Permite saber cuanto se esperaba y cuanto se conto para CADA metodo.
	 * Ejemplo:
	 *   Efectivo: esperado S/ 500, real S/ 498 -> faltante S/ 2
	 *   Tarjeta:  esperado S/ 300, real S/ 300 -> cuadre perfecto
	 *   Yape:     esperado S/ 200, real S/ 200 -> cuadre perfecto
	 */
	@OneToMany(mappedBy = "cierreCaja", cascade = CascadeType.ALL, orphanRemoval = true)
	@Builder.Default
	private List<DetalleCierreCaja> detalles = new ArrayList<>();

	@Column(name = "fecha_registro")
	@Builder.Default
	private LocalDateTime fechaRegistro = LocalDateTime.now();
}
