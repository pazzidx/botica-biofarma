package com.biofarma.inventario.domain.exception;

public class DatosVentaInvalidosException extends RuntimeException {

    public DatosVentaInvalidosException(String mensaje) {
        super(mensaje);
    }
}
