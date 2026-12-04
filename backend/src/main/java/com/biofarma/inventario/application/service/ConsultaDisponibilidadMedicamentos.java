package com.biofarma.inventario.application.service;

import com.biofarma.inventario.application.dto.MedicamentoDisponibilidadResponse;
import java.util.List;

/**
 * Contrato de aplicación para consultar disponibilidad base de medicamentos activos (DIP - H-10).
 * Desacopla {@code ConsultarDisponibilidadVentaUseCase} de la implementación concreta de búsqueda.
 */
public interface ConsultaDisponibilidadMedicamentos {

    List<MedicamentoDisponibilidadResponse> ejecutar(String termino, Integer limite);
}
