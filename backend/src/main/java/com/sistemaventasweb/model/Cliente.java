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
 * CLIENTE — Persona o empresa que compra en la tienda.
 *
 * En el POS, el cliente es OPCIONAL para Boletas (puede ser "Cliente General"),
 * pero es OBLIGATORIO para Facturas (se necesita el RUC de la empresa).
 *
 * Tipos de documento en Peru:
 *   DNI  = Documento Nacional de Identidad (personas naturales, 8 digitos)
 *   RUC  = Registro Unico de Contribuyente (empresas, 11 digitos)
 *   CE   = Carnet de Extranjeria (extranjeros)
 */
@Entity
@Table(name = "cliente")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Cliente {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long idCliente;

	/** Tipo de documento: "DNI", "RUC" o "CE" */
	@Column(name = "tipo_documento", length = 50)
	private String tipoDocumento;

	/** Numero del documento. Ejemplo: "12345678" (DNI) o "20123456789" (RUC) */
	@Column(name = "numero_documento", length = 50, unique = true)
	private String numeroDocumento;

	/** Nombre completo (persona) o razon social (empresa) */
	@Column(length = 100)
	private String nombre;

	@Column(length = 100)
	private String direccion;

	@Column(length = 50)
	private String telefono;

	/** Email opcional. Util para envio de facturacion electronica (futuro). */
	@Column(length = 100)
	private String email;

	@Column(columnDefinition = "boolean default true")
	@Builder.Default
	private Boolean activo = true;

	@Column(name = "fecha_registro")
	@Builder.Default
	private LocalDateTime fechaRegistro = LocalDateTime.now();
}
