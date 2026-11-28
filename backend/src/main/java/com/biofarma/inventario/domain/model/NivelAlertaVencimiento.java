package com.biofarma.inventario.domain.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Clasificación preventiva de proximidad al vencimiento de un lote con existencias (HU-07 / CA-03, CA-04).
 */
public enum NivelAlertaVencimiento {
    VENCIDO("Vencido", 1),
    PROXIMO_7_DIAS("Por vencer (<= 7 días)", 2),
    PROXIMO_15_DIAS("Por vencer (<= 15 días)", 3),
    PROXIMO_30_DIAS("Por vencer (<= 30 días)", 4);

    public static final int VENTANA_MAXIMA_DIAS = 30;

    private final String etiqueta;
    private final int prioridad;

    NivelAlertaVencimiento(String etiqueta, int prioridad) {
        this.etiqueta = etiqueta;
        this.prioridad = prioridad;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public int prioridad() {
        return prioridad;
    }

    /**
     * Evalúa si una fecha de vencimiento genera alerta respecto a {@code fechaReferencia}.
     *
     * @return nivel de alerta si ya venció o vence en los próximos 30 días calendario; vacío si supera los 30 días
     */
    public static Optional<NivelAlertaVencimiento> clasificar(LocalDate fechaVencimiento, LocalDate fechaReferencia) {
        if (fechaVencimiento == null || fechaReferencia == null) {
            return Optional.empty();
        }
        long diasRestantes = ChronoUnit.DAYS.between(fechaReferencia, fechaVencimiento);
        if (diasRestantes <= 0) {
            return Optional.of(VENCIDO);
        }
        if (diasRestantes <= 7) {
            return Optional.of(PROXIMO_7_DIAS);
        }
        if (diasRestantes <= 15) {
            return Optional.of(PROXIMO_15_DIAS);
        }
        if (diasRestantes <= VENTANA_MAXIMA_DIAS) {
            return Optional.of(PROXIMO_30_DIAS);
        }
        return Optional.empty();
    }
}
