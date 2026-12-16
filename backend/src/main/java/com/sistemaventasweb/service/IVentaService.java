package com.sistemaventasweb.service;

import java.util.List;

import com.sistemaventasweb.dto.VentaRequest;
import com.sistemaventasweb.dto.response.VentaResponse;

/**
 * IVentaService (S4) — registro y consulta de ventas del POS.
 */
public interface IVentaService {

	/**
	 * Registra una venta completa (numeracion correlativa, stock, IGV) para el
	 * usuario autenticado identificado por su correo.
	 */
	VentaResponse registrar(VentaRequest request, String correoUsuario);

	List<VentaResponse> listar();

	VentaResponse obtenerPorId(Long id);
}
