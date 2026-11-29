package com.biofarma.inventario.application.dto;

import java.math.BigDecimal;

/**
 * Línea inmutable del ticket de una venta confirmada.
 */
public record TicketItemResponse(
        Integer idDetalle,
        String nombreProducto,
        String numeroLote,
        int cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal
) {
}
