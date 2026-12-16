package com.sistemaventasweb.model;

import java.math.BigDecimal;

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
 * DETALLE_VENTA — Una linea del comprobante.
 *
 * Cada venta puede tener varios detalles (productos).
 * Ejemplo de una venta con 3 productos:
 *   Detalle 1: 2x Mouse Logitech   -> 2 x S/ 119.00 = S/ 238.00
 *   Detalle 2: 1x Teclado Redragon  -> 1 x S/ 189.00 = S/ 189.00
 *   Detalle 3: 3x Cable HDMI        -> 3 x S/  35.00 = S/ 105.00
 *                                                  TOTAL = S/ 532.00
 *
 * ¿Por que guardamos precioUnidad si el producto ya tiene precio?
 * Porque el precio del producto puede cambiar con el tiempo. Si hoy
 * vendemos un mouse a S/ 119 y manana sube a S/ 139, necesitamos
 * conservar el precio de la venta original para los reportes y el
 * historial. Por eso "copiamos" el precio al momento de la venta.
 */
@Entity
@Table(name = "detalle_venta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class DetalleVenta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long idDetalleVenta;

	/*
	 * @JsonIgnore = "ignorar este campo al convertir a JSON".
	 *
	 * ¿Por que es necesario?
	 * Sin esto, Spring genera un CICLO INFINITO al serializar:
	 *   Venta -> detalleVentas -> [DetalleVenta] -> venta -> detalleVentas -> ...
	 * El JSON nunca terminaria de generarse y el servidor se colgaria.
	 * Con @JsonIgnore, el campo "venta" se omite al enviar el JSON al frontend.
	 */
	@ManyToOne
	@JoinColumn(name = "id_venta")
	@JsonIgnore
	private Venta venta;

	/** El producto que se vendio */
	@ManyToOne
	@JoinColumn(name = "id_producto")
	private Producto producto;

	/** Cuantas unidades de este producto se vendieron */
	private Integer cantidad;

	/**
	 * Precio unitario AL MOMENTO de la venta.
	 * Se copia del producto.precio cuando se registra la venta.
	 * Si el precio del producto cambia despues, este no cambia.
	 */
	@Column(name = "precio_unidad", precision = 18, scale = 2)
	private BigDecimal precioUnidad;

	/**
	 * Importe total de esta linea: cantidad x precioUnidad.
	 * Ejemplo: 3 unidades x S/ 35.00 = S/ 105.00
	 */
	@Column(name = "importe_total", precision = 18, scale = 2)
	private BigDecimal importeTotal;

	@Column(columnDefinition = "boolean default true")
	@Builder.Default
	private Boolean activo = true;

	@Column(name = "fecha_registro")
	@Builder.Default
	private java.time.LocalDateTime fechaRegistro = java.time.LocalDateTime.now();

}
