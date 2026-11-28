package com.biofarma.inventario.application.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * DTO consolidado de alertas preventivas de inventario (HU-07).
 */
public record AlertasInventarioResponse(
        LocalDate fechaEvaluacion,
        int totalAlertas,
        int totalStockMinimo,
        int totalLotesVencidos,
        int totalPorVencer7Dias,
        int totalPorVencer15Dias,
        int totalPorVencer30Dias,
        List<AlertaStockResponse> alertasStockMinimo,
        List<AlertaVencimientoResponse> alertasVencimiento
) {
}
