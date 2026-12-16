package com.sistemaventasweb.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistemaventasweb.dto.response.MetodoPagoResponse;
import com.sistemaventasweb.repository.MetodoPagoRepository;

import lombok.RequiredArgsConstructor;

/*
 * MetodoPagoService (S4) — catalogo de metodos de pago activos.
 * Implementa IMetodoPagoService.
 */
@Service
@RequiredArgsConstructor
public class MetodoPagoService implements IMetodoPagoService {

	private final MetodoPagoRepository metodoPagoRepository;

	@Override
	@Transactional(readOnly = true)
	public List<MetodoPagoResponse> listar() {
		return metodoPagoRepository.findByActivoTrue().stream().map(MetodoPagoResponse::from).toList();
	}
}
