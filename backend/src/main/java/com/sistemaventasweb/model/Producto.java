package com.sistemaventasweb.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

/*
 * PRODUCTO — Representa un item del inventario de la tienda.
 *
 * Relacion con Categoria: Muchos productos pueden pertenecer a una categoria (ManyToOne).
 * Ejemplo: "Laptop HP" pertenece a la categoria "Laptops".
 *
 * CONCURRENCIA (@Version):
 * Imagina que dos vendedores venden el ultimo producto al mismo tiempo.
 * Sin control de concurrencia, ambos venderian el mismo producto y el stock
 * quedaria en negativo. @Version soluciona esto: cada vez que se guarda el
 * producto, el campo "version" se incrementa. Si alguien lo modifico antes
 * que tu, Spring detecta la diferencia y lanza un error en vez de corromper
 * los datos.
 */
@Entity
@Table(name = "producto")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long idProducto;

    /*
     * @Version = Optimistic Locking (bloqueo optimista).
     * No bloquea la fila en la BD, solo verifica que nadie la haya
     * modificado mientras tanto.
     */
    @Version
    private Long version;

    /** Codigo interno del producto, tipo SKU */
    @Column(length = 100, unique = true)
    private String codigo;

    @Column(length = 100)
    private String nombre;

    @Column(length = 200)
    private String descripcion;

    /*
     * Precio de COMPRA
     */
    @Column(name = "precio_compra", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal precioCompra = BigDecimal.ZERO;

    /*
     * Precio de VENTA
     */
    @Column(precision = 18, scale = 2)
    private BigDecimal precio;

    /** Stock actual */
    private Integer stock;

    /*
     * Stock minimo para alertas
     */
    @Column(name = "stock_minimo")
    @Builder.Default
    private Integer stockMinimo = 5;

    /*
     * ManyToOne = Muchos productos pueden tener UNA categoria.
     */
    @ManyToOne
    @JoinColumn(name = "id_categoria", nullable = false)
    private Categoria categoria;

    /*
     * Soft delete
     */
    @Column(columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean activo = true;

    @Column(name = "fecha_registro")
    @Builder.Default
    private LocalDateTime fechaRegistro = LocalDateTime.now();
}