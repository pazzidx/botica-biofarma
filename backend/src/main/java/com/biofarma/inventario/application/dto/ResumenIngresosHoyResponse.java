package com.biofarma.inventario.application.dto;

import java.time.LocalDate;

/**
 * KPIs reales del día actual para la cabecera de HU-06 (Ingresos de Mercadería).
 */
public record ResumenIngresosHoyResponse(
        LocalDate fecha,
        long ingresosRegistradosHoy,
        long unidadesBuenEstadoHoy,
        long unidadesFaltantesHoy
) {
}
