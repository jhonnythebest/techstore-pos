package com.sistemaventasweb.dto.response;

import java.math.BigDecimal;

/**
 * Fila del desglose por metodo de pago del turno abierto: { metodo, cantidad,
 * monto } — contrato exacto con EstadoCajaActual en models.ts.
 */
public record DesgloseMetodoResponse(String metodo, Integer cantidad, BigDecimal monto) {
}
