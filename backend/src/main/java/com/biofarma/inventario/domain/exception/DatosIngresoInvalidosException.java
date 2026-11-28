package com.biofarma.inventario.domain.exception;

/**
 * Excepción de negocio lanzada cuando un ingreso de mercadería incumple las
 * invariantes del dominio (HU-06 / CA-01, CA-03).
 */
public class DatosIngresoInvalidosException extends RuntimeException {

    public DatosIngresoInvalidosException(String message) {
        super(message);
    }
}
