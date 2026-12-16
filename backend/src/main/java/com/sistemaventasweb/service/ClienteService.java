package com.sistemaventasweb.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistemaventasweb.dto.ClienteRequest;
import com.sistemaventasweb.dto.response.ClienteResponse;
import com.sistemaventasweb.exception.BusinessConflictException;
import com.sistemaventasweb.exception.ResourceNotFoundException;
import com.sistemaventasweb.model.Cliente;
import com.sistemaventasweb.repository.ClienteRepository;

import lombok.RequiredArgsConstructor;

/*
 * ClienteService (S4) — logica de negocio de clientes: listado de activos,
 * guardado (nuevo / edicion) y eliminacion logica. Implementa IClienteService.
 */
@Service
@RequiredArgsConstructor
public class ClienteService implements IClienteService {

	private final ClienteRepository clienteRepository;

	@Override
	@Transactional(readOnly = true)
	public List<ClienteResponse> listar() {
		return clienteRepository.findByActivoTrue().stream().map(ClienteResponse::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public ClienteResponse obtenerPorId(Long id) {
		return ClienteResponse.from(buscarActivo(id));
	}

	@Override
	@Transactional
	public ClienteResponse crear(ClienteRequest request) {
		String documento = request.numeroDocumento().trim();
		if (clienteRepository.existsByNumeroDocumento(documento)) {
			throw new BusinessConflictException("Ya existe un cliente con ese numero de documento");
		}
		Cliente cliente = Cliente.builder().numeroDocumento(documento).build();
		copiarDatos(cliente, request);
		return ClienteResponse.from(clienteRepository.save(cliente));
	}

	@Override
	@Transactional
	public ClienteResponse actualizar(Long id, ClienteRequest request) {
		Cliente cliente = buscarActivo(id);
		String documento = request.numeroDocumento().trim();
		if (clienteRepository.existsByNumeroDocumentoAndIdClienteNot(documento, id)) {
			throw new BusinessConflictException("Ya existe un cliente con ese numero de documento");
		}
		cliente.setNumeroDocumento(documento);
		copiarDatos(cliente, request);
		return ClienteResponse.from(clienteRepository.save(cliente));
	}

	/** Eliminacion logica (activo = false), igual que en el sistema original. */
	@Override
	@Transactional
	public void eliminar(Long id) {
		Cliente cliente = buscarActivo(id);
		cliente.setActivo(false);
		clienteRepository.save(cliente);
	}

	private void copiarDatos(Cliente cliente, ClienteRequest request) {
		cliente.setTipoDocumento(request.tipoDocumento());
		cliente.setNombre(request.nombre().trim());
		cliente.setDireccion(request.direccion());
		cliente.setTelefono(request.telefono());
		cliente.setEmail(request.email());
	}

	private Cliente buscarActivo(Long id) {
		return clienteRepository.findById(id).filter(c -> !Boolean.FALSE.equals(c.getActivo()))
				.orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado"));
	}
}
