package com.biofarma.inventario.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Elemento del resumen vigente de inventario de medicamentos activos al cierre (HU-12 / CA-02).
 */
public record InventarioCierreItem(
        Integer idProducto,
        String codigo,
        String nombre,
        String presentacion,
        BigDecimal precioUnitario,
        int stockActual,
        int stockMinimo,
        EstadoStockCierre estado
) {

    public static InventarioCierreItem evaluar(Medicamento medicamento, int stockActual) {
        int stockNormalizado = Math.max(stockActual, 0);
        EstadoStockCierre estado = calcularEstado(stockNormalizado, medicamento.getStockMinimo());
        BigDecimal precio = medicamento.getPrecioVenta() == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : medicamento.getPrecioVenta().setScale(2, RoundingMode.HALF_UP);

        return new InventarioCierreItem(
                medicamento.getIdProducto(),
                medicamento.getCodigoProducto(),
                medicamento.getNombreComercial(),
                medicamento.getPresentacion(),
                precio,
                stockNormalizado,
                medicamento.getStockMinimo(),
                estado
        );
    }

    private static EstadoStockCierre calcularEstado(int stockActual, int stockMinimo) {
        if (stockActual <= 0) {
            return EstadoStockCierre.AGOTADO;
        }
        if (stockActual <= stockMinimo) {
            return EstadoStockCierre.STOCK_BAJO;
        }
        return EstadoStockCierre.NORMAL;
    }
}
