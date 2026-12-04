package com.biofarma.inventario.domain.repository;

/**
 * Puerto de escritura para actualizar existencias de inventario de forma atómica (ISP - H-11).
 */
public interface StockComandoRepository {

    /**
     * Incrementa de forma atómica el stock actual del producto (HU-06 / CA-05).
     *
     * @param idProducto identificador del medicamento
     * @param cantidad cantidad recibida en buen estado (nunca incluye faltantes)
     * @return cantidad de filas actualizadas
     */
    int incrementarStock(Integer idProducto, int cantidad);

    /**
     * Decrementa de forma atómica el stock actual del producto al confirmar una venta (HU-08),
     * validando que exista stock suficiente para evitar saldos negativos.
     *
     * @param idProducto identificador del medicamento
     * @param cantidad cantidad vendida (> 0)
     * @return cantidad de filas actualizadas (0 si el producto no existe o el stock es insuficiente)
     */
    int decrementarStock(Integer idProducto, int cantidad);
}
