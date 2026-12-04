package com.biofarma.inventario.domain.repository;

import java.util.Collection;
import java.util.Map;

/**
 * Puerto de solo lectura para consultar existencias vigentes en inventario (ISP - H-11).
 * Utilizado por casos de uso de consulta, alertas y reportes sin exponer operaciones mutadoras.
 */
public interface StockConsultaRepository {

    /**
     * Obtiene el stock vigente consolidado para cada identificador de producto solicitado.
     *
     * @param idsProductos colección de identificadores de medicamentos activos
     * @return mapa {@code idProducto -> stockActual}
     */
    Map<Integer, Integer> obtenerStockActualPorProductos(Collection<Integer> idsProductos);

    /**
     * Obtiene el stock vigente de un único producto.
     *
     * @param idProducto identificador del medicamento
     * @return stock actual, o {@code 0} si el producto no existe
     */
    int obtenerStockActual(Integer idProducto);
}
