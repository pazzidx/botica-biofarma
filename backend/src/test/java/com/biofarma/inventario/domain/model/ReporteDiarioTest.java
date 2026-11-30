package com.biofarma.inventario.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReporteDiarioTest {

    @Test
    void deberiaConsolidarVentasConfirmadasYClasificarEstadoDeInventario() {
        LocalDate fecha = LocalDate.of(2026, 11, 29);

        Venta venta1 = new Venta(
                1, "T-001", 2, "trab01", "Lucia Gomez",
                LocalDateTime.of(2026, 11, 29, 9, 30),
                new BigDecimal("25.555"), "COMPLETADA",
                List.of(new DetalleVenta(1, 10, "Paracetamol", "L-1", 3, new BigDecimal("8.50"), new BigDecimal("25.50")))
        );
        Venta venta2 = new Venta(
                2, "T-002", 2, "trab01", "Lucia Gomez",
                LocalDateTime.of(2026, 11, 29, 12, 15),
                new BigDecimal("14.445"), "COMPLETADA",
                List.of(new DetalleVenta(2, 11, "Ibuprofeno", "L-2", 2, new BigDecimal("7.22"), new BigDecimal("14.45")))
        );
        Venta venta3 = new Venta(
                3, "T-003", 3, "trab02", "Rosa Paredes",
                LocalDateTime.of(2026, 11, 29, 17, 0),
                new BigDecimal("50.00"), "COMPLETADA",
                List.of(new DetalleVenta(3, 12, "Amoxicilina", "L-3", 5, new BigDecimal("10.00"), new BigDecimal("50.00")))
        );
        Venta ventaAnulada = new Venta(
                4, "T-004", 3, "trab02", "Rosa Paredes",
                LocalDateTime.of(2026, 11, 29, 18, 0),
                new BigDecimal("100.00"), "ANULADA",
                List.of(new DetalleVenta(4, 12, "Amoxicilina", "L-3", 10, new BigDecimal("10.00"), new BigDecimal("100.00")))
        );

        Medicamento medNormal = Medicamento.reconstruir(
                1, "MED-001", "Amoxicilina 500mg", "Amoxicilina", "Caja x 12", "Portugal",
                new BigDecimal("10.00"), 10, true, true, LocalDateTime.now()
        );
        Medicamento medBajo = Medicamento.reconstruir(
                2, "MED-002", "Ibuprofeno 400mg", "Ibuprofeno", "Caja x 20", "Genfar",
                new BigDecimal("7.50"), 10, false, true, LocalDateTime.now()
        );
        Medicamento medAgotado = Medicamento.reconstruir(
                3, "MED-003", "Paracetamol 500mg", "Paracetamol", "Caja x 20", "Genfar",
                new BigDecimal("5.00"), 5, false, true, LocalDateTime.now()
        );
        Medicamento medInactivo = Medicamento.reconstruir(
                4, "MED-004", "Antiguo Jarabe", "Jarabe", "Frasco", "Lab",
                new BigDecimal("12.00"), 5, false, false, LocalDateTime.now()
        );

        ReporteDiario reporte = ReporteDiario.consolidar(
                fecha,
                List.of(venta1, venta2, venta3, ventaAnulada),
                List.of(medNormal, medBajo, medAgotado, medInactivo),
                Map.of(1, 25, 2, 10, 3, 0, 4, 50)
        );

        assertEquals(fecha, reporte.fechaConsultada());
        assertEquals(new BigDecimal("90.00"), reporte.totalVendidoSoles());
        assertEquals(10, reporte.totalUnidadesVendidas());
        assertEquals(3, reporte.cantidadVentas());
        assertEquals(2, reporte.totalAlertasStock());

        assertEquals(2, reporte.desgloseTrabajadoras().size());
        assertEquals("trab02", reporte.desgloseTrabajadoras().get(0).codigoUsuario());
        assertEquals(new BigDecimal("50.00"), reporte.desgloseTrabajadoras().get(0).montoRecaudadoSoles());
        assertEquals(1, reporte.desgloseTrabajadoras().get(0).cantidadVentas());

        assertEquals("trab01", reporte.desgloseTrabajadoras().get(1).codigoUsuario());
        assertEquals(new BigDecimal("40.00"), reporte.desgloseTrabajadoras().get(1).montoRecaudadoSoles());
        assertEquals(2, reporte.desgloseTrabajadoras().get(1).cantidadVentas());

        assertEquals(3, reporte.inventarioCierre().size());
        assertEquals("Normal", reporte.inventarioCierre().get(0).estado().etiqueta());
        assertEquals("Stock Bajo", reporte.inventarioCierre().get(1).estado().etiqueta());
        assertEquals("Agotado", reporte.inventarioCierre().get(2).estado().etiqueta());
    }

    @Test
    void deberiaRetornarCerosYListasLimpiasCuandoNoHayVentas() {
        LocalDate fecha = LocalDate.of(2026, 11, 20);
        Medicamento med = Medicamento.reconstruir(
                1, "MED-001", "Paracetamol 500mg", "Paracetamol", "Caja x 20", "Genfar",
                new BigDecimal("12.50"), 10, false, true, LocalDateTime.now()
        );

        ReporteDiario reporte = ReporteDiario.consolidar(fecha, List.of(), List.of(med), Map.of(1, 30));

        assertEquals(new BigDecimal("0.00"), reporte.totalVendidoSoles());
        assertEquals(0, reporte.totalUnidadesVendidas());
        assertEquals(0, reporte.cantidadVentas());
        assertEquals(0, reporte.totalAlertasStock());
        assertTrue(reporte.desgloseTrabajadoras().isEmpty());
        assertEquals(1, reporte.inventarioCierre().size());
    }
}
