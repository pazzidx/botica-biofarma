package com.biofarma.inventario.domain.exception;

/**
 * Excepción de negocio lanzada cuando se intenta registrar un ingreso de
 * mercadería sobre un medicamento inactivo (HU-06 / CA-01).
 */
public class MedicamentoInactivoException extends RuntimeException {

    public MedicamentoInactivoException(String codigoProducto) {
        super("El medicamento con código " + codigoProducto
                + " está inactivo y no admite ingresos de mercadería.");
    }
}
