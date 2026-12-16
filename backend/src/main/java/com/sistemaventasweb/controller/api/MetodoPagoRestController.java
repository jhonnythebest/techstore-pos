package com.sistemaventasweb.controller.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sistemaventasweb.dto.response.MetodoPagoResponse;
import com.sistemaventasweb.service.IMetodoPagoService;

import lombok.RequiredArgsConstructor;

/*
 * MetodoPagoRestController (S4/S5) — delega exclusivamente en IMetodoPagoService
 * y responde MetodoPagoResponse (nunca la entidad).
 */
@RestController
@RequestMapping("/api/metodos-pago")
@RequiredArgsConstructor
public class MetodoPagoRestController {

	private final IMetodoPagoService metodoPagoService;

	@GetMapping
	public List<MetodoPagoResponse> listar() {
		return metodoPagoService.listar();
	}
}
