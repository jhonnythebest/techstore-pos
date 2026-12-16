package com.sistemaventasweb.dto.response;

/**
 * Fila del top de productos vendidos: { nombre, cantidad } — contrato exacto
 * con DashboardResumen en models.ts.
 */
public record TopProductoResponse(String nombre, Long cantidad) {
}
