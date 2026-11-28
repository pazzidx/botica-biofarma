package com.biofarma.inventario.domain.repository;

import com.biofarma.inventario.domain.model.IngresoInventario;
import com.biofarma.inventario.domain.model.IngresoInventarioResumen;
import java.util.List;

/**
 * Puerto de salida para la persistencia de movimientos de ingreso de mercadería (HU-06).
 */
public interface IngresoInventarioRepository {

    IngresoInventario save(IngresoInventario ingreso);

    List<IngresoInventarioResumen> listarRecientes();
}
