package com.sistemaventasweb.model;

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
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long idUsuario;

	@Column(length = 60)
	private String nombres;

	@Column(length = 60)
	private String apellidos;

	@Column(length = 60)
	private String correo;

	@Column(length = 100)
	@JsonIgnore
	private String clave;

	@ManyToOne
	@JoinColumn(name = "id_rol")
	private Rol rol;

	@Column(columnDefinition = "boolean default true")
	@Builder.Default
	private Boolean activo = true;

	@Column(name = "fecha_registro")
	@Builder.Default
	private LocalDateTime fechaRegistro = LocalDateTime.now();
}
