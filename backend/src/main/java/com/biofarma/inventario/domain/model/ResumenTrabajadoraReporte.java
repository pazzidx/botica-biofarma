package com.biofarma.inventario.domain.model;

import java.math.BigDecimal;

/**
 * Resumen de ventas diarias agrupado por trabajadora responsable (HU-12 / CA-01).
 */
public record ResumenTrabajadoraReporte(
        Integer idUsuario,
        String codigoUsuario,
        String nombreCompleto,
        int cantidadVentas,
        BigDecimal montoRecaudadoSoles
) {
}
