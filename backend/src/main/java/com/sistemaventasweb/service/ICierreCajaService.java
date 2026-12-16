package com.sistemaventasweb.service;

import java.math.BigDecimal;
import java.util.List;

import com.sistemaventasweb.dto.CierreCajaRequest;
import com.sistemaventasweb.dto.response.CierreCajaResponse;
import com.sistemaventasweb.dto.response.EstadoCajaActualResponse;

/**
 * ICierreCajaService (S4) — arqueo de caja (apertura y cierre de turno).
 */
public interface ICierreCajaService {

	List<CierreCajaResponse> listar(String correoUsuario);

	/** Estado del turno actual del usuario: { abierta, cierre, totales }. */
	EstadoCajaActualResponse estadoActual(String correoUsuario);

	CierreCajaResponse abrir(String correoUsuario, BigDecimal montoApertura);

	CierreCajaResponse cerrar(Long idCierre, CierreCajaRequest request, String correoUsuario);
}
