package com.biofarma.inventario.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.biofarma.inventario.application.dto.ReporteDiarioResponse;
import com.biofarma.inventario.application.mapper.ReporteDiarioMapper;
import com.biofarma.inventario.domain.exception.FechaReporteInvalidaException;
import com.biofarma.inventario.domain.model.DetalleVenta;
import com.biofarma.inventario.domain.model.Medicamento;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import com.biofarma.inventario.domain.repository.StockInventarioRepository;
import com.biofarma.inventario.domain.repository.VentaRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GenerarReporteDiarioUseCaseTest {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final Clock CLOCK_FIJO = Clock.fixed(Instant.parse("2026-11-29T15:00:00Z"), ZONA_LIMA);

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private MedicamentoRepository medicamentoRepository;

    @Mock
    private StockInventarioRepository stockInventarioRepository;

    private GenerarReporteDiarioUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GenerarReporteDiarioUseCase(
                ventaRepository,
                medicamentoRepository,
                stockInventarioRepository,
                new ReporteDiarioMapper(),
                CLOCK_FIJO
        );
    }

    @Test
    void deberiaCalcularTotalesUnidadesDesgloseYInventarioParaFechaEspecifica() {
        LocalDate fecha = LocalDate.of(2026, 11, 28);
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 28, 0, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 11, 29, 0, 0);

        Venta v1 = new Venta(
                10, "T-2026-0010", 2, "trab01", "Lucia Gomez",
                LocalDateTime.of(2026, 11, 28, 9, 15),
                new BigDecimal("25.00"), "COMPLETADA",
                List.of(new DetalleVenta(1, 1, "Paracetamol 500mg", "LOT-A", 2, new BigDecimal("12.50"), new BigDecimal("25.00")))
        );
        Venta v2 = new Venta(
                11, "T-2026-0011", 2, "trab01", "Lucia Gomez",
                LocalDateTime.of(2026, 11, 28, 16, 40),
                new BigDecimal("30.50"), "COMPLETADA",
                List.of(
                        new DetalleVenta(2, 1, "Paracetamol 500mg", "LOT-A", 1, new BigDecimal("12.50"), new BigDecimal("12.50")),
                        new DetalleVenta(3, 2, "Amoxicilina 500mg", "LOT-B", 1, new BigDecimal("18.00"), new BigDecimal("18.00"))
                )
        );
        Venta v3 = new Venta(
                12, "T-2026-0012", 3, "trab02", "Rosa Paredes",
                LocalDateTime.of(2026, 11, 28, 19, 10),
                new BigDecimal("18.00"), "COMPLETADA",
                List.of(new DetalleVenta(4, 2, "Amoxicilina 500mg", "LOT-B", 1, new BigDecimal("18.00"), new BigDecimal("18.00")))
        );

        Medicamento med1 = Medicamento.reconstruir(
                1, "MED-001", "Paracetamol 500mg", "Paracetamol", "Caja x 20", "Genfar",
                new BigDecimal("12.50"), 10, false, true, LocalDateTime.now()
        );
        Medicamento med2 = Medicamento.reconstruir(
                2, "MED-002", "Amoxicilina 500mg", "Amoxicilina", "Caja x 12", "Portugal",
                new BigDecimal("18.00"), 5, true, true, LocalDateTime.now()
        );

        when(ventaRepository.listarPorRangoFecha(inicio, fin)).thenReturn(List.of(v1, v2, v3));
        when(medicamentoRepository.findByActivo(true)).thenReturn(List.of(med1, med2));
        when(stockInventarioRepository.obtenerStockActualPorProductos(List.of(1, 2)))
                .thenReturn(Map.of(1, 4, 2, 0));

        ReporteDiarioResponse response = useCase.ejecutar("2026-11-28");

        assertEquals(fecha, response.fechaConsultada());
        assertEquals(new BigDecimal("73.50"), response.totalVendidoSoles());
        assertEquals(5, response.totalUnidadesVendidas());
        assertEquals(3, response.cantidadVentas());
        assertEquals(2, response.totalAlertasStock());

        assertEquals(2, response.desgloseTrabajadoras().size());
        assertEquals("trab01", response.desgloseTrabajadoras().get(0).codigoUsuario());
        assertEquals("Lucia Gomez", response.desgloseTrabajadoras().get(0).nombreCompleto());
        assertEquals(2, response.desgloseTrabajadoras().get(0).cantidadVentas());
        assertEquals(new BigDecimal("55.50"), response.desgloseTrabajadoras().get(0).montoRecaudadoSoles());

        assertEquals("trab02", response.desgloseTrabajadoras().get(1).codigoUsuario());
        assertEquals(1, response.desgloseTrabajadoras().get(1).cantidadVentas());
        assertEquals(new BigDecimal("18.00"), response.desgloseTrabajadoras().get(1).montoRecaudadoSoles());

        assertEquals(2, response.inventarioCierre().size());
        assertEquals("MED-002", response.inventarioCierre().get(0).codigo());
        assertEquals("Agotado", response.inventarioCierre().get(0).estado());
        assertEquals("MED-001", response.inventarioCierre().get(1).codigo());
        assertEquals("Stock Bajo", response.inventarioCierre().get(1).estado());
    }

    @Test
    void deberiaUsarFechaActualDelServidorYDevolverCerosSinVentas() {
        LocalDate hoy = LocalDate.of(2026, 11, 29);
        Medicamento med = Medicamento.reconstruir(
                1, "MED-001", "Paracetamol 500mg", "Paracetamol", "Caja x 20", "Genfar",
                new BigDecimal("12.50"), 10, false, true, LocalDateTime.now()
        );

        when(ventaRepository.listarPorRangoFecha(hoy.atStartOfDay(), hoy.plusDays(1).atStartOfDay()))
                .thenReturn(List.of());
        when(medicamentoRepository.findByActivo(true)).thenReturn(List.of(med));
        when(stockInventarioRepository.obtenerStockActualPorProductos(List.of(1))).thenReturn(Map.of(1, 25));

        ReporteDiarioResponse response = useCase.ejecutar((String) null);

        assertEquals(hoy, response.fechaConsultada());
        assertEquals(new BigDecimal("0.00"), response.totalVendidoSoles());
        assertEquals(0, response.totalUnidadesVendidas());
        assertEquals(0, response.cantidadVentas());
        assertNotNull(response.desgloseTrabajadoras());
        assertTrue(response.desgloseTrabajadoras().isEmpty());
        assertEquals(1, response.inventarioCierre().size());
        assertEquals("Normal", response.inventarioCierre().get(0).estado());
        verify(ventaRepository).listarPorRangoFecha(hoy.atStartOfDay(), hoy.plusDays(1).atStartOfDay());
    }

    @Test
    void deberiaRechazarFormatoOFechaCalendarioInvalida() {
        assertThrows(FechaReporteInvalidaException.class, () -> useCase.ejecutar("29-11-2026"));
        assertThrows(FechaReporteInvalidaException.class, () -> useCase.ejecutar("2026-13-01"));
        assertThrows(FechaReporteInvalidaException.class, () -> useCase.ejecutar("2026-02-30"));
        assertThrows(FechaReporteInvalidaException.class, () -> useCase.ejecutar("no-es-fecha"));
        verifyNoInteractions(ventaRepository, medicamentoRepository, stockInventarioRepository);
    }
}
