package com.biofarma.inventario.domain.exception;

public class StockInsuficienteException extends RuntimeException {

    private final int disponible;

    public StockInsuficienteException(String medicamento, int disponible) {
        super("Stock insuficiente para " + medicamento + ". Cantidad disponible: " + disponible + ".");
        this.disponible = disponible;
    }

    public int getDisponible() {
        return disponible;
    }
}
