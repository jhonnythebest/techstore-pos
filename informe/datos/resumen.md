# Métricas del sistema TechStore POS

Generado: 2026-12-16 12:29 · Fuente: base de datos `db_techstore` y API REST (medicion en vivo).

## 1. Indicadores operativos

| Indicador | Formula | Valor |
|---|---|---|
| Ventas registradas | COUNT(venta) | 93 |
| Monto vendido acumulado | SUM(venta.total) | S/ 74,370.50 |
| Ventas de los ultimos 30 dias | COUNT(venta.fecha_registro >= hoy - 30) | 88 |
| Monto de los ultimos 30 dias | SUM(total) ultimos 30 dias | S/ 68,826.90 |
| Ticket promedio (30 dias) | SUM(total) / COUNT(venta) | S/ 782.12 |
| Facturas emitidas (30 dias) | COUNT(tipo_documento = FACTURA) | 21 |
| Ventas con cliente identificado (30 dias) | COUNT(id_cliente IS NOT NULL) | 52 (59.1%) |
| Ventas vinculadas a un turno de caja | ventas.id_cierre IS NOT NULL / ventas nuevas | 87 de 93 (93.5%) — las 6 previas a la regla no tienen turno |
| Cierres de caja cuadrados | diferencia = 0 / cierres | 27 de 30 (90.0%) — 3 con faltante/sobrante, S/ 49.00 en total |
| Comprobantes duplicados | GROUP BY serie, numero HAVING COUNT > 1 | 0 |
| Stock negativo | stock < 0 | 0 |
| Productos con stock bajo minimo | stock <= stock_minimo (activos) | 0 de 30 |
| Valor de inventario a costo | SUM(stock * precio_compra) | S/ 100,730.00 |
| Latencia de registro de venta (API) | medicion previa de 10 cobros reales (turno de prueba abierto y cerrado por el script) | promedio 32 ms · p50 32 ms · min 24 ms · max 45 ms (arqueo del turno de medicion: diferencia 0.00) |

Dashboard en vivo: ventasHoy=2, ventasMes=S/ 39,279.60, totalVentas=93, productos=30, clientes=26.

Archivos CSV: ventas_por_dia.csv, ventas_por_metodo_pago.csv, ventas_por_vendedor.csv, top_productos.csv, cierres_caja.csv (separador ";").

## 2. Borrador de objetivos SMART (capitulo 2.1 del informe)

Objetivo 1 — Reducir el tiempo medio de registro de una venta de 3 minutos (registro manual en cuaderno, estimacion del diagnostico) a menos de 5 segundos con el POS al cabo de 2 semanas de uso.
Indicador: %Reduccion = 1 - TiempoConSistema / TiempoSinSistema = 1 - (0.032 s de API + ~20 s de interaccion del cajero) / 180 s ≈ 88.9% (la API responde en 32 ms; el resto es digitacion).

Objetivo 2 — Lograr que el 100% de las ventas quede vinculado a un turno de caja y que al menos el 95% de los arqueos diarios cierre con diferencia S/ 0 al cabo de 1 mes.
Indicador: ventas con turno = 93.5% (100% en las ventas posteriores a la regla); arqueos cuadrados = 90.0% (27/30).

Objetivo 3 — Mantener en 0 los comprobantes con numeracion duplicada y en 0 los productos con stock negativo tras 93 ventas, durante el ciclo completo.
Indicador: duplicados = 0; stock negativo = 0; stock bajo minimo alertado = 0 productos.

Objetivo 4 (opcional) — Reducir las diferencias de arqueo acumuladas a menos del 0.5% del monto esperado mensual al cabo de 1 mes.
Indicador: suma|diferencia| / suma(monto_esperado) = S/ 49.00 / S/ 71,691.00.
