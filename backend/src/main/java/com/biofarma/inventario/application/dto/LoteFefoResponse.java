package com.biofarma.inventario.application.dto;

import java.time.LocalDate;

/**
 * DTO de salida para la pestaña Control por Lotes (FEFO) en HU-06.
 */
public record LoteFefoResponse(
        Integer idLote,
        Integer idProducto,
        String codigoProducto,
        String nombreMedicamento,
        String presentacion,
        String numeroLote,
        LocalDate fechaVencimiento,
        int cantidadActual,
        String estadoVigencia
) {
}
