package com.sistemaventasweb.service;

import java.util.List;

import com.sistemaventasweb.dto.ClienteRequest;
import com.sistemaventasweb.dto.response.ClienteResponse;

/**
 * IClienteService (S4) — logica de negocio de clientes.
 */
public interface IClienteService {

	List<ClienteResponse> listar();

	ClienteResponse obtenerPorId(Long id);

	ClienteResponse crear(ClienteRequest request);

	ClienteResponse actualizar(Long id, ClienteRequest request);

	/** Eliminacion logica (activo = false). */
	void eliminar(Long id);
}
