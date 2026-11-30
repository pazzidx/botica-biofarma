package com.biofarma.inventario.application.dto;

import java.math.BigDecimal;

/**
 * DTO de resumen de existencias de medicamento activo al cierre (HU-12 / CA-02).
 */
public record InventarioCierreDTO(
        Integer idProducto,
        String codigo,
        String nombre,
        String presentacion,
        BigDecimal precioUnitario,
        int stockActual,
        int stockMinimo,
        String estado
) {
}
