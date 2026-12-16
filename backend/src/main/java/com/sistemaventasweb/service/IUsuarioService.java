package com.sistemaventasweb.service;

import java.util.List;

import com.sistemaventasweb.dto.UsuarioRequest;
import com.sistemaventasweb.dto.response.RolResponse;
import com.sistemaventasweb.dto.response.UsuarioResponse;

/**
 * IUsuarioService (S4) — logica de negocio de usuarios (solo
 * ADMINISTRADOR, resuelto en SecurityConfig).
 */
public interface IUsuarioService {

	/** Todos los usuarios (activos e inactivos: el listado muestra su estado). */
	List<UsuarioResponse> listar();

	List<RolResponse> listarRoles();

	UsuarioResponse obtenerPorId(Long id);

	/** Crea el usuario con la clave cifrada en BCrypt. */
	UsuarioResponse crear(UsuarioRequest request);

	UsuarioResponse actualizar(Long id, UsuarioRequest request);

	/** Desactivacion logica (activo = false); correoActual evita auto-baja. */
	void desactivar(Long id, String correoActual);
}
