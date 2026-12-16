package com.sistemaventasweb.service;

import java.util.List;

import com.sistemaventasweb.dto.VentaRequest;
import com.sistemaventasweb.dto.response.VentaResponse;

/**
 * IVentaService (S4) — registro, consulta y anulación de ventas del POS.
 */
public interface IVentaService {

	VentaResponse registrar(VentaRequest request, String correoUsuario);

	List<VentaResponse> listar();

	VentaResponse obtenerPorId(Long id);

	/**
	 * Anula una venta activa y revierte el stock de sus productos.
	 */
	VentaResponse anular(Long id);
}
