package com.biofarma.inventario.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * DTO de respuesta consolidada del reporte diario de ventas e inventario (HU-12).
 */
public record ReporteDiarioResponse(
        LocalDate fechaConsultada,
        BigDecimal totalVendidoSoles,
        int totalUnidadesVendidas,
        int cantidadVentas,
        int totalAlertasStock,
        List<ResumenTrabajadoraReporteDTO> desgloseTrabajadoras,
        List<InventarioCierreDTO> inventarioCierre
) {
}
