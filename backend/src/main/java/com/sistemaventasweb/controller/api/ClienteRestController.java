package com.sistemaventasweb.controller.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sistemaventasweb.dto.ClienteRequest;
import com.sistemaventasweb.dto.response.ClienteResponse;
import com.sistemaventasweb.service.IClienteService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/*
 * ClienteRestController (S4/S5) — delega exclusivamente en IClienteService
 * y responde ClienteResponse (nunca la entidad).
 */
@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
public class ClienteRestController {

	private final IClienteService clienteService;

	@GetMapping
	public List<ClienteResponse> listar() {
		return clienteService.listar();
	}

	@GetMapping("/{id}")
	public ClienteResponse obtener(@PathVariable Long id) {
		return clienteService.obtenerPorId(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ClienteResponse crear(@Valid @RequestBody ClienteRequest request) {
		return clienteService.crear(request);
	}

	@PutMapping("/{id}")
	public ClienteResponse actualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest request) {
		return clienteService.actualizar(id, request);
	}

	/** Eliminacion logica (activo = false), igual que en el sistema original. */
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void eliminar(@PathVariable Long id) {
		clienteService.eliminar(id);
	}
}
