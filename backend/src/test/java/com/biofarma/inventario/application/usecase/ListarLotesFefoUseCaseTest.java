package com.biofarma.inventario.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.biofarma.inventario.application.dto.LoteFefoResponse;
import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.model.Medicamento;
import com.biofarma.inventario.domain.repository.LoteRepository;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ListarLotesFefoUseCaseTest {

    @Mock
    private LoteRepository loteRepository;

    @Mock
    private MedicamentoRepository medicamentoRepository;

    @Test
    void deberiaClasificarLotesFefoEnRojoAmarilloYVerdeManteniendoOrden() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-04T12:00:00Z"), ZoneId.of("UTC"));
        ListarLotesFefoUseCase useCase = new ListarLotesFefoUseCase(loteRepository, medicamentoRepository, clock);

        Medicamento med = Medicamento.reconstruir(
                1, "MED-001", "Paracetamol 500mg", "Paracetamol", "Caja x 20 tabletas",
                "Genfar", new BigDecimal("10.00"), 5, false, true, LocalDateTime.of(2026, 1, 1, 0, 0)
        );
        Lote vencido = Lote.reconstruir(10, 1, "L-ROJO", null, LocalDate.of(2026, 12, 4), 10, 4, null, null, null);
        Lote seisMeses = Lote.reconstruir(11, 1, "L-AMARILLO", null, LocalDate.of(2027, 6, 4), 10, 8, null, null, null);
        Lote vigente = Lote.reconstruir(12, 1, "L-VERDE", null, LocalDate.of(2027, 6, 5), 10, 12, null, null, null);

        when(medicamentoRepository.findAll()).thenReturn(List.of(med));
        when(loteRepository.listarConStockOrdenadosFefo()).thenReturn(List.of(vencido, seisMeses, vigente));

        List<LoteFefoResponse> resultado = useCase.ejecutar();

        assertEquals(3, resultado.size());
        assertEquals("L-ROJO", resultado.get(0).numeroLote());
        assertEquals("ROJO", resultado.get(0).estadoVigencia());
        assertEquals("L-AMARILLO", resultado.get(1).numeroLote());
        assertEquals("AMARILLO", resultado.get(1).estadoVigencia());
        assertEquals("L-VERDE", resultado.get(2).numeroLote());
        assertEquals("VERDE", resultado.get(2).estadoVigencia());
    }
}
