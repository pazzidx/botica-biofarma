package com.biofarma.inventario.domain.repository;

import java.util.Collection;
import java.util.Map;

/**
 * Puerto de consulta de existencias vigentes en inventario (HU-05 / integración HU-06).
 * Desacopla la consulta de stock de la entidad de catálogo Medicamento.
 */
public interface StockInventarioRepository {

    /**
     * Obtiene el stock vigente consolidado para cada identificador de producto solicitado.
     *
     * @param idsProductos colección de identificadores de medicamentos activos
     * @return mapa {@code idProducto -> stockActual}
     */
    Map<Integer, Integer> obtenerStockActualPorProductos(Collection<Integer> idsProductos);

    /**
     * Incrementa de forma atómica el stock actual del producto (HU-06 / CA-05).
     *
     * @param idProducto identificador del medicamento
     * @param cantidad cantidad recibida en buen estado (nunca incluye faltantes)
     * @return cantidad de filas actualizadas
     */
    int incrementarStock(Integer idProducto, int cantidad);

    /**
     * Obtiene el stock vigente de un único producto.
     *
     * @param idProducto identificador del medicamento
     * @return stock actual, o {@code 0} si el producto no existe
     */
    int obtenerStockActual(Integer idProducto);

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
