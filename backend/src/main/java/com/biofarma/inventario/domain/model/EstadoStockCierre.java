package com.biofarma.inventario.domain.model;

/**
 * Estado de existencias de un medicamento activo al cierre del reporte diario (HU-12 / CA-02).
 */
public enum EstadoStockCierre {
    NORMAL("Normal"),
    STOCK_BAJO("Stock Bajo"),
    AGOTADO("Agotado");

    private final String etiqueta;

    EstadoStockCierre(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public boolean requiereAtencion() {
        return this == STOCK_BAJO || this == AGOTADO;
    }
}
