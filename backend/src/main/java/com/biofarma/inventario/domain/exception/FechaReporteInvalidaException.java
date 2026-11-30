package com.biofarma.inventario.domain.exception;

/**
 * Excepción de dominio lanzada cuando la fecha solicitada para un reporte no cumple el formato YYYY-MM-DD
 * o no representa una fecha calendario válida (HU-12 / CA-03).
 */
public class FechaReporteInvalidaException extends RuntimeException {

    public FechaReporteInvalidaException(String message) {
        super(message);
    }
}
