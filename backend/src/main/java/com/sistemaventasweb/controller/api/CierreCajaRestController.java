package com.sistemaventasweb.controller.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sistemaventasweb.dto.AperturaCajaRequest;
import com.sistemaventasweb.dto.CierreCajaRequest;
import com.sistemaventasweb.dto.response.CierreCajaResponse;
import com.sistemaventasweb.dto.response.EstadoCajaActualResponse;
import com.sistemaventasweb.service.ICierreCajaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/*
 * CierreCajaRestController (S4/S5) — delega exclusivamente en ICierreCajaService
 * y responde CierreCajaResponse / EstadoCajaActualResponse (nunca la entidad).
 */
@RestController
@RequestMapping("/api/caja")
@RequiredArgsConstructor
public class CierreCajaRestController {

	private final ICierreCajaService cierreCajaService;

	@GetMapping
	public List<CierreCajaResponse> listar(Authentication authentication) {
		return cierreCajaService.listar(authentication.getName());
	}

	@GetMapping("/actual")
	public EstadoCajaActualResponse estadoActual(Authentication authentication) {
		return cierreCajaService.estadoActual(authentication.getName());
	}

	@PostMapping("/abrir")
	@ResponseStatus(HttpStatus.CREATED)
	public CierreCajaResponse abrir(@Valid @RequestBody AperturaCajaRequest request,
			Authentication authentication) {
		return cierreCajaService.abrir(authentication.getName(), request.montoApertura());
	}

	@PostMapping("/{id}/cerrar")
	public CierreCajaResponse cerrar(@PathVariable Long id, @Valid @RequestBody CierreCajaRequest request,
			Authentication authentication) {
		return cierreCajaService.cerrar(id, request, authentication.getName());
	}
}
