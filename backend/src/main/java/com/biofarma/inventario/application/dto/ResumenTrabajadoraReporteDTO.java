package com.biofarma.inventario.application.dto;

import java.math.BigDecimal;

/**
 * DTO de desglose de ventas por trabajadora en el reporte diario (HU-12 / CA-01).
 */
public record ResumenTrabajadoraReporteDTO(
        Integer idUsuario,
        String codigoUsuario,
        String nombreCompleto,
        int cantidadVentas,
        BigDecimal montoRecaudadoSoles
) {
}
