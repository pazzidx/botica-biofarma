package com.biofarma.inventario.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Modelo de dominio puro que consolida las ventas diarias y el estado vigente del inventario (HU-12).
 */
public record ReporteDiario(
        LocalDate fechaConsultada,
        BigDecimal totalVendidoSoles,
        int totalUnidadesVendidas,
        int cantidadVentas,
        int totalAlertasStock,
        List<ResumenTrabajadoraReporte> desgloseTrabajadoras,
        List<InventarioCierreItem> inventarioCierre
) {

    private static final String ESTADO_VENTA_CONFIRMADA = "COMPLETADA";

    public static ReporteDiario consolidar(
            LocalDate fechaConsultada,
            List<Venta> ventasDelDia,
            List<Medicamento> medicamentosActivos,
            Map<Integer, Integer> stockPorProducto
    ) {
        List<Venta> ventasConfirmadas = (ventasDelDia == null ? List.<Venta>of() : ventasDelDia)
                .stream()
                .filter(ReporteDiario::esVentaConfirmada)
                .toList();

        BigDecimal totalVendido = BigDecimal.ZERO;
        int totalUnidades = 0;
        Map<Integer, AcumuladorTrabajadora> acumuladoPorUsuario = new LinkedHashMap<>();

        for (Venta venta : ventasConfirmadas) {
            BigDecimal montoVenta = venta.getTotal() == null ? BigDecimal.ZERO : venta.getTotal();
            totalVendido = totalVendido.add(montoVenta);
            totalUnidades += venta.getCantidadItems();

            acumuladoPorUsuario
                    .computeIfAbsent(venta.getIdUsuario(), id -> new AcumuladorTrabajadora(
                            id,
                            venta.getCodigoUsuario(),
                            venta.obtenerResponsableVisible()
                    ))
                    .registrar(montoVenta);
        }

        List<ResumenTrabajadoraReporte> desglose = acumuladoPorUsuario.values().stream()
                .map(AcumuladorTrabajadora::toResumen)
                .sorted(Comparator
                        .comparing(ResumenTrabajadoraReporte::montoRecaudadoSoles).reversed()
                        .thenComparing(
                                item -> item.nombreCompleto() == null ? "" : item.nombreCompleto(),
                                String.CASE_INSENSITIVE_ORDER
                        ))
                .toList();

        Map<Integer, Integer> mapaStock = stockPorProducto == null ? Map.of() : stockPorProducto;
        List<InventarioCierreItem> inventario = (medicamentosActivos == null ? List.<Medicamento>of() : medicamentosActivos)
                .stream()
                .filter(Medicamento::isActivo)
                .map(med -> InventarioCierreItem.evaluar(med, mapaStock.getOrDefault(med.getIdProducto(), 0)))
                .sorted(Comparator.comparing(InventarioCierreItem::nombre, String.CASE_INSENSITIVE_ORDER))
                .toList();

        int alertasStock = (int) inventario.stream()
                .filter(item -> item.estado().requiereAtencion())
                .count();

        return new ReporteDiario(
                fechaConsultada,
                totalVendido.setScale(2, RoundingMode.HALF_UP),
                totalUnidades,
                ventasConfirmadas.size(),
                alertasStock,
                desglose,
                inventario
        );
    }

    private static boolean esVentaConfirmada(Venta venta) {
        return venta != null
                && venta.getEstado() != null
                && ESTADO_VENTA_CONFIRMADA.equalsIgnoreCase(venta.getEstado().trim());
    }

    private static final class AcumuladorTrabajadora {
        private final Integer idUsuario;
        private final String codigoUsuario;
        private final String nombreCompleto;
        private int cantidadVentas;
        private BigDecimal montoTotal = BigDecimal.ZERO;

        private AcumuladorTrabajadora(Integer idUsuario, String codigoUsuario, String nombreCompleto) {
            this.idUsuario = idUsuario;
            this.codigoUsuario = codigoUsuario == null ? "" : codigoUsuario;
            this.nombreCompleto = nombreCompleto == null || nombreCompleto.isBlank()
                    ? this.codigoUsuario
                    : nombreCompleto;
        }

        private void registrar(BigDecimal monto) {
            this.cantidadVentas++;
            this.montoTotal = this.montoTotal.add(monto);
        }

        private ResumenTrabajadoraReporte toResumen() {
            return new ResumenTrabajadoraReporte(
                    idUsuario,
                    codigoUsuario,
                    nombreCompleto,
                    cantidadVentas,
                    montoTotal.setScale(2, RoundingMode.HALF_UP)
            );
        }
    }
}
