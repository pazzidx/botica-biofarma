package com.biofarma.inventario.application.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Datos de presentación de un ticket interno, derivados de una venta persistida.
 */
public record TicketVentaResponse(
        Integer idVenta,
        String encabezado,
        String tipoComprobante,
        String numeroOperacion,
        String numeroTicket,
        LocalDateTime fechaHora,
        String trabajadoraResponsable,
        String codigoTrabajadora,
        String estado,
        String codigoMoneda,
        String simboloMoneda,
        int totalUnidades,
        BigDecimal total,
        List<TicketItemResponse> items
) {
    public TicketVentaResponse {
        items = List.copyOf(items);
    }
}
