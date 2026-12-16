package com.sistemaventasweb.controller.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sistemaventasweb.dto.VentaRequest;
import com.sistemaventasweb.dto.response.VentaResponse;
import com.sistemaventasweb.service.IVentaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/ventas")
@RequiredArgsConstructor
public class VentaRestController {

	private final IVentaService ventaService;

	@GetMapping
	public List<VentaResponse> listar() {
		return ventaService.listar();
	}

	@GetMapping("/{id}")
	public VentaResponse obtener(@PathVariable Long id) {
		return ventaService.obtenerPorId(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public VentaResponse registrar(@Valid @RequestBody VentaRequest request, Authentication authentication) {
		return ventaService.registrar(request, authentication.getName());
	}

	@PutMapping("/{id}/anular")
	public VentaResponse anular(@PathVariable Long id) {
		return ventaService.anular(id);
	}
}
