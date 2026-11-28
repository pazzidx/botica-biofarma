package com.biofarma.inventario.domain.exception;

/**
 * Excepción de negocio lanzada cuando un número de lote ya existe asociado a
 * otro medicamento distinto (HU-06 / CA-03).
 */
public class LoteDuplicadoException extends RuntimeException {

    public LoteDuplicadoException(String numeroLote) {
        super("El número de lote " + numeroLote
                + " ya está registrado para otro medicamento. Verifique el lote ingresado.");
    }
}
