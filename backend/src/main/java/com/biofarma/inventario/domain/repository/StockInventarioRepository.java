package com.biofarma.inventario.domain.repository;

/**
 * Puerto compuesto de inventario que unifica consulta ({@link StockConsultaRepository})
 * y actualización atómica ({@link StockComandoRepository}) para casos de uso que
 * requieren lectura y escritura en la misma transacción.
 */
public interface StockInventarioRepository extends StockConsultaRepository, StockComandoRepository {
}
