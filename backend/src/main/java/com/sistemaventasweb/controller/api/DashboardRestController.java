package com.sistemaventasweb.controller.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sistemaventasweb.dto.response.DashboardResumenResponse;
import com.sistemaventasweb.service.IDashboardService;

import lombok.RequiredArgsConstructor;

/*
 * DashboardRestController (S4/S5) — delega exclusivamente en IDashboardService
 * y responde DashboardResumenResponse (contrato exacto de models.ts).
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardRestController {

	private final IDashboardService dashboardService;

	@GetMapping
	public DashboardResumenResponse resumen() {
		return dashboardService.resumen();
	}
}
