package com.biofarma.inventario.domain.repository;

import com.biofarma.inventario.domain.model.Lote;
import java.util.Optional;

/**
 * Puerto de salida para la persistencia de lotes de medicamentos (HU-06).
 */
public interface LoteRepository {

    Optional<Lote> buscarPorNumeroLote(String numeroLote);

    Lote save(Lote lote);
}
