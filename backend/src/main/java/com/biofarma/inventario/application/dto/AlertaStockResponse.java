package com.biofarma.inventario.application.dto;

/**
 * DTO de respuesta para una alerta de reposición por stock mínimo (HU-07).
 */
public record AlertaStockResponse(
        Integer idProducto,
        String codigoProducto,
        String nombreComercial,
        String presentacion,
        int stockActual,
        int stockMinimo,
        boolean agotado,
        String motivo
) {
}
