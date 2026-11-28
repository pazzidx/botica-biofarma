package com.biofarma.inventario.application.dto;

import java.time.LocalDate;

/**
 * DTO de respuesta para una alerta de lote vencido o próximo a vencer (HU-07).
 */
public record AlertaVencimientoResponse(
        Integer idLote,
        Integer idProducto,
        String codigoProducto,
        String nombreComercial,
        String presentacion,
        String numeroLote,
        LocalDate fechaVencimiento,
        int cantidadActual,
        long diasRestantes,
        String nivelAlerta,
        String etiquetaNivel,
        int prioridad,
        String motivo
) {
}
