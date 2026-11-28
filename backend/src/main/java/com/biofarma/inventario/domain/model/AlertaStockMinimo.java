package com.biofarma.inventario.domain.model;

import java.util.Optional;

/**
 * Alerta preventiva de reposición cuando un medicamento activo alcanza o desciende
 * de su stock mínimo configurado (HU-07 / CA-01, CA-02, CA-05).
 */
public record AlertaStockMinimo(
        Integer idProducto,
        String codigoProducto,
        String nombreComercial,
        String presentacion,
        int stockActual,
        int stockMinimo,
        boolean agotado,
        String motivo
) {

    /**
     * Evalúa si un medicamento activo requiere alerta de stock mínimo.
     */
    public static Optional<AlertaStockMinimo> evaluar(Medicamento medicamento, int stockActual) {
        if (medicamento == null || !medicamento.isActivo()) {
            return Optional.empty();
        }
        if (stockActual > medicamento.getStockMinimo()) {
            return Optional.empty();
        }
        boolean estaAgotado = stockActual <= 0;
        String motivo = estaAgotado
                ? "Stock agotado (mínimo configurado: " + medicamento.getStockMinimo() + " unid.)."
                : "Stock actual (" + stockActual + " unid.) en nivel mínimo o inferior ("
                        + medicamento.getStockMinimo() + " unid.).";

        return Optional.of(new AlertaStockMinimo(
                medicamento.getIdProducto(),
                medicamento.getCodigoProducto(),
                medicamento.getNombreComercial(),
                medicamento.getPresentacion(),
                Math.max(stockActual, 0),
                medicamento.getStockMinimo(),
                estaAgotado,
                motivo
        ));
    }
}
