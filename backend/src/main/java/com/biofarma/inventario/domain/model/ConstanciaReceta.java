package com.biofarma.inventario.domain.model;

import com.biofarma.inventario.domain.exception.DatosVentaInvalidosException;

public record ConstanciaReceta(String codigo, String observacion) {

    public static final int MAX_CODIGO = 50;
    public static final int MAX_OBSERVACION = 255;

    public ConstanciaReceta {
        if (codigo == null || codigo.isBlank() || observacion == null || observacion.isBlank()) {
            throw new DatosVentaInvalidosException(
                    "Complete el código o número de receta y la observación de la constancia.");
        }

        codigo = codigo.strip();
        observacion = observacion.strip();
        if (codigo.length() > MAX_CODIGO || observacion.length() > MAX_OBSERVACION) {
            throw new DatosVentaInvalidosException(
                    "El código de receta admite hasta 50 caracteres y la observación hasta 255.");
        }
    }
}
