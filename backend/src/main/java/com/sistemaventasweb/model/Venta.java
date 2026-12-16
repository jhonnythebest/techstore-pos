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
 * VENTA — Cabecera del comprobante de venta (Boleta o Factura).
 *
 * Estructura de una venta en el mundo real:
 *   VENTA (cabecera)  ->  quien compro, cuanto pago, que metodo uso
 *     |-- DETALLE 1   ->  producto A, cantidad 2, precio unitario
 *     |-- DETALLE 2   ->  producto B, cantidad 1, precio unitario
 *
 * En la BD esto son DOS tablas: venta (cabecera) y detalle_venta (lineas).
 * La relacion es OneToMany: una venta tiene muchos detalles.
 *
 * SERIE + NUMERO (numeracion correlativa):
 * En Peru, los comprobantes tienen serie y numero. Ejemplo:
 *   Boleta:  B001-00000001, B001-00000002, B001-00000003...
 *   Factura: F001-00000001, F001-00000002...
 * La serie la define el tipo de documento, el numero se autoincrementa.
 * Esto se maneja en la tabla comprobante_numero con bloqueo pesimista.
 */
@Entity
@Table(name = "venta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Venta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long idVenta;

	/** Serie del comprobante: "B001" para Boleta, "F001" para Factura */
	@Column(length = 10)
	private String serie;

	/** Numero correlativo: 1, 2, 3... se autoincrementa por tipo de documento */
	private Long numero;

	/** El cajero/vendedor que realizo la venta (quien esta logueado en el POS) */
	@ManyToOne
	@JoinColumn(name = "id_usuario")
	private Usuario usuario;

	/** El cliente que recibe el comprobante. Obligatorio para Factura (RUC). */
	@ManyToOne
	@JoinColumn(name = "id_cliente")
	private Cliente cliente;

	/*
	 * Metodo de pago: Efectivo, Tarjeta, Yape, Plin o Transferencia.
	 * Se guarda como FK a la tabla metodo_pago (no como texto libre)
	 * para mantener consistencia y poder hacer reportes por metodo.
	 */
	@ManyToOne
	@JoinColumn(name = "id_metodo_pago")
	private MetodoPago metodoPago;

	/** Turno de caja en el que se registro la venta (no se vende sin caja abierta). */
	@ManyToOne(optional = false)
	@JoinColumn(name = "id_cierre")
	private CierreCaja cierreCaja;

	/** "Boleta" o "Factura" — determina el tipo de comprobante impreso */
	@Column(name = "tipo_documento", length = 50)
	private String tipoDocumento;

	/*
	 * SUBTOTAL = total SIN IGV.
	 * Se calcula: subtotal = total / 1.18
	 * Ejemplo: si total = S/ 118.00 -> subtotal = S/ 100.00
	 *
	 * ¿Por que dividir entre 1.18?
	 * Porque el precio de venta YA incluye el IGV.
	 * Para sacar la parte sin IGV, "descontamos" el 18%.
	 */
	@Column(precision = 18, scale = 2)
	@Builder.Default
	private BigDecimal subtotal = BigDecimal.ZERO;

	/*
	 * IGV = Impuesto General a las Ventas (18% en Peru).
	 * Se calcula: igv = total - subtotal
	 * Ejemplo: total = S/ 118.00, subtotal = S/ 100.00 -> igv = S/ 18.00
	 */
	@Column(precision = 18, scale = 2)
	@Builder.Default
	private BigDecimal igv = BigDecimal.ZERO;

	/** TOTAL = lo que el cliente paga (IGV incluido). Es la suma de todos los detalles. */
	@Column(precision = 18, scale = 2)
	private BigDecimal total;

	/** Dinero que el cliente entrego al cajero (solo aplica para pago en efectivo) */
	@Column(name = "importe_recibido", precision = 18, scale = 2)
	private BigDecimal importeRecibido;

	/*
	 * CAMBIO = lo que el cajero devuelve al cliente.
	 * Se calcula: cambio = importeRecibido - total
	 * Ejemplo: total = S/ 75.50, recibido = S/ 100.00 -> cambio = S/ 24.50
	 * Si el metodo no es efectivo, el cambio es 0 o negativo.
	 */
	@Column(name = "importe_cambio", precision = 18, scale = 2)
	private BigDecimal importeCambio;

	@Column(columnDefinition = "boolean default true")
	@Builder.Default
	private Boolean activo = true;

	/*
	 * OneToMany = una venta tiene MUCHOS detalles (productos vendidos).
	 *
	 * cascade = CascadeType.ALL: si eliminas la venta, se eliminan sus detalles.
	 * orphanRemoval = true: si quitas un detalle de la lista, se borra de la BD.
	 *
	 * ¿Por que @Builder.Default?
	 * Porque Lombok @Builder crearia la lista como null por defecto.
	 * Con @Builder.Default le decimos que use new ArrayList<>().
	 */
	@OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
	@Builder.Default
	private List<DetalleVenta> detalleVentas = new ArrayList<>();

	@Column(name = "fecha_registro")
	@Builder.Default
	private LocalDateTime fechaRegistro = LocalDateTime.now();

	/*
	 * Metodo helper para agregar detalles manteniendo la relacion bidireccional.
	 *
	 * ¿Por que es necesario?
	 * Cuando agregas un DetalleVenta a la lista, el detalle tambien necesita
	 * saber a que venta pertenece (detalle.setVenta(this)). Sin este metodo,
	 * el detalle quedaria en la lista pero sin referencia a la venta, y la
	 * FK en la BD seria null.
	 */
	public void agregarDetalle(DetalleVenta detalle) {
		detalleVentas.add(detalle);
		detalle.setVenta(this);
	}
}
