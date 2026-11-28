package com.biofarma.inventario.application.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO de salida con la trazabilidad completa de un ingreso de mercadería (HU-06).
 * {@code stockActualResultante} solo se informa en el registro (POST).
 */
public record IngresoInventarioResponse(
        Integer idIngreso,
        Integer idProducto,
        String codigoProducto,
        String nombreMedicamento,
        String numeroLote,
        LocalDate fechaVencimiento,
        int cantidadIngresada,
        Integer cantidadFaltante,
        String observacion,
        String usuarioRegistro,
        LocalDateTime fechaRegistro,
        Integer stockActualResultante
) {
}
