package com.biofarma.inventario.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

public record RegistrarVentaRequest(
        @NotEmpty(message = "Agregue al menos un medicamento.")
        List<@NotNull @Valid Item> items,
        String codigoReceta,
        String observacionReceta
) {
    public record Item(
            @NotNull @Positive Integer idProducto,
            @NotNull @Positive(message = "La cantidad debe ser mayor que cero.")
            @Digits(integer = 10, fraction = 0, message = "La cantidad debe ser un número entero.")
            @DecimalMax("2147483647") BigDecimal cantidad
    ) {}
}
