package com.biofarma.inventario.domain.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Alerta preventiva de lote vencido o próximo a vencer (30, 15 o 7 días) con existencias
 * disponibles (HU-07 / CA-03, CA-04, CA-05).
 */
public record AlertaVencimientoLote(
        Integer idLote,
        Integer idProducto,
        String codigoProducto,
        String nombreComercial,
        String presentacion,
        String numeroLote,
        LocalDate fechaVencimiento,
        int cantidadActual,
        long diasRestantes,
        NivelAlertaVencimiento nivelAlerta,
        String motivo
) {

    /**
     * Evalúa un lote con stock positivo de un medicamento activo contra la fecha de referencia.
     */
    public static Optional<AlertaVencimientoLote> evaluar(
            Lote lote,
            Medicamento medicamento,
            LocalDate fechaReferencia
    ) {
        if (lote == null || medicamento == null || !medicamento.isActivo()) {
            return Optional.empty();
        }
        if (lote.getCantidadActual() <= 0 || fechaReferencia == null) {
            return Optional.empty();
        }

        Optional<NivelAlertaVencimiento> nivelOpt = NivelAlertaVencimiento.clasificar(
                lote.getFechaVencimiento(),
                fechaReferencia
        );
        if (nivelOpt.isEmpty()) {
            return Optional.empty();
        }

        long diasRestantes = ChronoUnit.DAYS.between(fechaReferencia, lote.getFechaVencimiento());
        NivelAlertaVencimiento nivel = nivelOpt.get();
        String motivo = construirMotivo(nivel, diasRestantes);

        return Optional.of(new AlertaVencimientoLote(
                lote.getIdLote(),
                medicamento.getIdProducto(),
                medicamento.getCodigoProducto(),
                medicamento.getNombreComercial(),
                medicamento.getPresentacion(),
                lote.getNumeroLote(),
                lote.getFechaVencimiento(),
                lote.getCantidadActual(),
                diasRestantes,
                nivel,
                motivo
        ));
    }

    private static String construirMotivo(NivelAlertaVencimiento nivel, long diasRestantes) {
        if (nivel == NivelAlertaVencimiento.VENCIDO) {
            if (diasRestantes == 0) {
                return "Lote vence hoy; retirar del mostrador para evitar su comercialización.";
            }
            long diasTranscurridos = Math.abs(diasRestantes);
            return "Lote vencido hace " + diasTranscurridos
                    + (diasTranscurridos == 1 ? " día" : " días")
                    + "; retirar del mostrador.";
        }
        return "Lote próximo a vencer en " + diasRestantes
                + (diasRestantes == 1 ? " día" : " días")
                + " (" + nivel.etiqueta() + ").";
    }
}
