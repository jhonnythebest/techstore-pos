package com.sistemaventasweb.controller.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sistemaventasweb.dto.response.ReniecPersonaResponse;
import com.sistemaventasweb.service.IReniecService;

import lombok.RequiredArgsConstructor;

/**
 * Proxy de consulta RENIEC por DNI (S12). Autenticado con JWT (cualquier rol):
 * el frontend lo usa para autocompletar los datos del cliente al registrar por
 * DNI, sin exponer el token de decolecta.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/reniec")
public class ReniecRestController {

	private final IReniecService reniecService;

	@GetMapping("/dni")
	public ReniecPersonaResponse dni(@RequestParam("numero") String numero) {
		return reniecService.consultarDni(numero);
	}
}
