package com.sistemaventasweb.service;

import java.util.List;

import com.sistemaventasweb.dto.response.MetodoPagoResponse;

/**
 * IMetodoPagoService (S4) — catalogo de metodos de pago.
 */
public interface IMetodoPagoService {

	List<MetodoPagoResponse> listar();
}
