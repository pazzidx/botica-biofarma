package com.biofarma.inventario.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AlertaDomainTest {

    private static Medicamento medicamentoActivo(int stockMinimo) {
        return Medicamento.reconstruir(
                1,
                "MED-001",
                "Paracetamol 500mg",
                "Paracetamol",
                "Caja x 20",
                "Genfar",
                new BigDecimal("10.00"),
                stockMinimo,
                false,
                true,
                LocalDateTime.now()
        );
    }

    private static Lote loteConVencimiento(LocalDate fechaVencimiento, int cantidadActual) {
        return Lote.reconstruir(
                10,
                1,
                "LOT-2026-01",
                null,
                fechaVencimiento,
                100,
                cantidadActual,
                null,
                new BigDecimal("10.00"),
                LocalDateTime.now()
        );
    }

    @Test
    void deberiaGenerarAlertaCuandoStockEsIgualOInferiorAlMinimo() {
        Optional<AlertaStockMinimo> enLimite = AlertaStockMinimo.evaluar(medicamentoActivo(10), 10);
        assertTrue(enLimite.isPresent());
        assertFalse(enLimite.get().agotado());

        Optional<AlertaStockMinimo> agotado = AlertaStockMinimo.evaluar(medicamentoActivo(10), 0);
        assertTrue(agotado.isPresent());
        assertTrue(agotado.get().agotado());
    }

    @Test
    void noDeberiaGenerarAlertaCuandoStockSuperaAlMinimo() {
        Optional<AlertaStockMinimo> normal = AlertaStockMinimo.evaluar(medicamentoActivo(10), 11);
        assertTrue(normal.isEmpty());
    }

    @Test
    void deberiaClasificarLotesVencidosYProximosEnLimites30_15_7Dias() {
        LocalDate hoy = LocalDate.of(2026, 11, 28);
        Medicamento med = medicamentoActivo(10);

        assertEquals(
                NivelAlertaVencimiento.VENCIDO,
                AlertaVencimientoLote.evaluar(loteConVencimiento(hoy.minusDays(1), 5), med, hoy)
                        .orElseThrow().nivelAlerta()
        );
        assertEquals(
                NivelAlertaVencimiento.VENCIDO,
                AlertaVencimientoLote.evaluar(loteConVencimiento(hoy, 5), med, hoy)
                        .orElseThrow().nivelAlerta()
        );
        assertEquals(
                NivelAlertaVencimiento.PROXIMO_7_DIAS,
                AlertaVencimientoLote.evaluar(loteConVencimiento(hoy.plusDays(7), 5), med, hoy)
                        .orElseThrow().nivelAlerta()
        );
        assertEquals(
                NivelAlertaVencimiento.PROXIMO_15_DIAS,
                AlertaVencimientoLote.evaluar(loteConVencimiento(hoy.plusDays(8), 5), med, hoy)
                        .orElseThrow().nivelAlerta()
        );
        assertEquals(
                NivelAlertaVencimiento.PROXIMO_15_DIAS,
                AlertaVencimientoLote.evaluar(loteConVencimiento(hoy.plusDays(15), 5), med, hoy)
                        .orElseThrow().nivelAlerta()
        );
        assertEquals(
                NivelAlertaVencimiento.PROXIMO_30_DIAS,
                AlertaVencimientoLote.evaluar(loteConVencimiento(hoy.plusDays(16), 5), med, hoy)
                        .orElseThrow().nivelAlerta()
        );
        assertEquals(
                NivelAlertaVencimiento.PROXIMO_30_DIAS,
                AlertaVencimientoLote.evaluar(loteConVencimiento(hoy.plusDays(30), 5), med, hoy)
                        .orElseThrow().nivelAlerta()
        );
        assertTrue(
                AlertaVencimientoLote.evaluar(loteConVencimiento(hoy.plusDays(31), 5), med, hoy).isEmpty()
        );
        assertTrue(
                AlertaVencimientoLote.evaluar(loteConVencimiento(hoy.plusDays(5), 0), med, hoy).isEmpty()
        );
    }
}
