package com.biofarma.inventario.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.biofarma.inventario.application.dto.AlertasInventarioResponse;
import com.biofarma.inventario.application.mapper.AlertaInventarioMapper;
import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.model.Medicamento;
import com.biofarma.inventario.domain.repository.LoteRepository;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import com.biofarma.inventario.domain.repository.StockInventarioRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ObtenerAlertasInventarioUseCaseTest {

    @Mock
    private MedicamentoRepository medicamentoRepository;

    @Mock
    private StockInventarioRepository stockInventarioRepository;

    @Mock
    private LoteRepository loteRepository;

    private ObtenerAlertasInventarioUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ObtenerAlertasInventarioUseCase(
                medicamentoRepository,
                stockInventarioRepository,
                loteRepository,
                new AlertaInventarioMapper()
        );
    }

    @Test
    void deberiaConsolidarAlertasDeStockMinimoYVencimientos() {
        LocalDate hoy = LocalDate.of(2026, 11, 28);
        Medicamento med1 = Medicamento.reconstruir(
                1, "MED-001", "Paracetamol 500mg", "Paracetamol", "Caja x 20", "Genfar",
                new BigDecimal("10.00"), 10, false, true, LocalDateTime.now()
        );
        Medicamento med2 = Medicamento.reconstruir(
                2, "MED-002", "Amoxicilina 500mg", "Amoxicilina", "Caja x 12", "Portugal",
                new BigDecimal("15.00"), 5, true, true, LocalDateTime.now()
        );

        when(medicamentoRepository.findByActivo(true)).thenReturn(List.of(med1, med2));
        when(stockInventarioRepository.obtenerStockActualPorProductos(List.of(1, 2)))
                .thenReturn(Map.of(1, 8, 2, 20));

        Lote loteVencido = Lote.reconstruir(
                10, 1, "LOT-VENC", null, hoy.minusDays(2), 10, 4, null,
                new BigDecimal("10.00"), LocalDateTime.now()
        );
        Lote lote7 = Lote.reconstruir(
                11, 2, "LOT-7D", null, hoy.plusDays(5), 20, 10, null,
                new BigDecimal("15.00"), LocalDateTime.now()
        );
        Lote lote30 = Lote.reconstruir(
                12, 2, "LOT-30D", null, hoy.plusDays(25), 20, 10, null,
                new BigDecimal("15.00"), LocalDateTime.now()
        );

        when(loteRepository.listarConStockVencimientoHasta(hoy.plusDays(30)))
                .thenReturn(List.of(loteVencido, lote7, lote30));

        AlertasInventarioResponse response = useCase.ejecutar(hoy);

        assertEquals(4, response.totalAlertas());
        assertEquals(1, response.totalStockMinimo());
        assertEquals(1, response.totalLotesVencidos());
        assertEquals(1, response.totalPorVencer7Dias());
        assertEquals(0, response.totalPorVencer15Dias());
        assertEquals(1, response.totalPorVencer30Dias());
        assertEquals("MED-001", response.alertasStockMinimo().get(0).codigoProducto());
        assertEquals("VENCIDO", response.alertasVencimiento().get(0).nivelAlerta());
    }
}
