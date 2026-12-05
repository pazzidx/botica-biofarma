package com.biofarma.inventario.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * DTO de entrada para registrar un ingreso de mercadería con lote, vencimiento
 * y faltantes (HU-06). Soporta tanto un medicamento existente ({@code idProducto})
 * como el alta atómica de un medicamento nuevo ({@code nuevoMedicamento}, exclusivo ADMINISTRADORA).
 */
public record RegistrarIngresoRequest(
        Integer idProducto,

        @NotBlank(message = "El número de lote es obligatorio.")
        @Size(max = 50, message = "El número de lote no puede superar los 50 caracteres.")
        String numeroLote,

        @NotNull(message = "La cantidad recibida en buen estado es obligatoria.")
        @Min(value = 1, message = "La cantidad recibida en buen estado debe ser mayor a cero.")
        Integer cantidadBuenEstado,

        @NotNull(message = "La fecha de vencimiento es obligatoria.")
        @Future(message = "La fecha de vencimiento debe ser estrictamente posterior a la fecha actual.")
        LocalDate fechaVencimiento,

        @Min(value = 0, message = "La cantidad de unidades faltantes no puede ser negativa.")
        Integer cantidadFaltante,

        @Size(max = 255, message = "La observación no puede superar los 255 caracteres.")
        String observacionFaltantes,

        @Valid
        RegistrarMedicamentoRequest nuevoMedicamento
) {
    public RegistrarIngresoRequest(
            Integer idProducto,
            String numeroLote,
            Integer cantidadBuenEstado,
            LocalDate fechaVencimiento,
            Integer cantidadFaltante,
            String observacionFaltantes
    ) {
        this(idProducto, numeroLote, cantidadBuenEstado, fechaVencimiento, cantidadFaltante, observacionFaltantes, null);
    }
}
