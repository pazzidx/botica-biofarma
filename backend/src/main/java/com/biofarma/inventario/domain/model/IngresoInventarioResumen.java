package com.biofarma.inventario.domain.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Modelo de lectura con la trazabilidad completa de un ingreso de mercadería
 * (HU-06 / CA-04). Se usa para el historial ordenado del más reciente al más antiguo.
 */
public record IngresoInventarioResumen(
        Integer idIngreso,
        Integer idProducto,
        String codigoProducto,
        String nombreMedicamento,
        String numeroLote,
        LocalDate fechaVencimiento,
        int cantidadRecibida,
        Integer cantidadFaltante,
        String observacionFaltantes,
        String usuarioRegistro,
        LocalDateTime fechaIngreso
) {
}
