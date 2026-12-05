package com.biofarma.inventario.domain.repository;

import com.biofarma.inventario.domain.model.Lote;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Puerto de salida para la persistencia de lotes de medicamentos (HU-06, HU-07).
 */
public interface LoteRepository {

    Optional<Lote> buscarPorNumeroLote(String numeroLote);

    Lote save(Lote lote);

    /**
     * Lista lotes con cantidad actual mayor a cero cuya fecha de vencimiento sea
     * menor o igual a {@code fechaCorte}, ordenados del más próximo a vencer al más lejano.
     */
    List<Lote> listarConStockVencimientoHasta(LocalDate fechaCorte);

    /**
     * Lista lotes vigentes (no vencidos y con stock disponible) de un producto,
     * ordenados por FEFO (fecha de vencimiento ascendente y luego identificador de lote)
     * con bloqueo pesimista para descuento concurrente seguro (HU-08 / ST-08.1).
     */
    List<Lote> listarVigentesFefo(Integer idProducto, LocalDate fechaReferencia);

    /**
     * Lista todos los lotes con stock positivo ordenados por fecha de vencimiento ascendente (FEFO)
     * para la vista de Control por Lotes (HU-06).
     */
    List<Lote> listarConStockOrdenadosFefo();

    Map<Integer, Long> obtenerStockVigente(List<Integer> idsProductos, LocalDate fechaReferencia);
}
