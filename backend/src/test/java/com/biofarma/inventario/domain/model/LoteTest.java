package com.biofarma.inventario.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.biofarma.inventario.domain.exception.DatosIngresoInvalidosException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class LoteTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 28);

    @Test
    void deberiaCrearLoteValidoNormalizandoCampos() {
        Lote lote = Lote.crearNuevo(
                1,
                " LOT-2027-A ",
                " RS-EN00123 ",
                LocalDate.of(2027, 8, 31),
                100,
                new BigDecimal("8.00"),
                new BigDecimal("12.50"),
                HOY
        );

        assertNull(lote.getIdLote());
        assertEquals(1, lote.getIdProducto());
        assertEquals("LOT-2027-A", lote.getNumeroLote());
        assertEquals("RS-EN00123", lote.getRegistroSanitario());
        assertEquals(LocalDate.of(2027, 8, 31), lote.getFechaVencimiento());
        assertEquals(100, lote.getCantidadInicial());
        assertEquals(100, lote.getCantidadActual());
        assertEquals(new BigDecimal("8.00"), lote.getPrecioCompra());
        assertEquals(new BigDecimal("12.50"), lote.getPrecioVenta());
    }

    @Test
    void deberiaRechazarNumeroDeLoteVacioOExcesivamenteLargo() {
        assertThrows(DatosIngresoInvalidosException.class, () -> Lote.crearNuevo(
                1, "   ", null, LocalDate.of(2027, 8, 31), 10, null, null, HOY
        ));

        assertThrows(DatosIngresoInvalidosException.class, () -> Lote.crearNuevo(
                1, "L".repeat(51), null, LocalDate.of(2027, 8, 31), 10, null, null, HOY
        ));
    }

    @Test
    void deberiaRechazarFechaDeVencimientoNulaONoPosteriorALaFechaActual() {
        assertThrows(DatosIngresoInvalidosException.class, () -> Lote.crearNuevo(
                1, "LOT-1", null, null, 10, null, null, HOY
        ));

        assertThrows(DatosIngresoInvalidosException.class, () -> Lote.crearNuevo(
                1, "LOT-1", null, HOY, 10, null, null, HOY
        ));

        assertThrows(DatosIngresoInvalidosException.class, () -> Lote.crearNuevo(
                1, "LOT-1", null, HOY.minusDays(1), 10, null, null, HOY
        ));

        DatosIngresoInvalidosException exSeisMeses = assertThrows(
                DatosIngresoInvalidosException.class,
                () -> Lote.crearNuevo(1, "LOT-1", null, HOY.plusMonths(6), 10, null, null, HOY)
        );
        assertEquals(Lote.MENSAJE_VIGENCIA_MINIMA, exSeisMeses.getMessage());
    }

    @Test
    void deberiaRechazarCantidadRecibidaMenorOIgualACero() {
        assertThrows(DatosIngresoInvalidosException.class, () -> Lote.crearNuevo(
                1, "LOT-1", null, LocalDate.of(2027, 8, 31), 0, null, null, HOY
        ));

        assertThrows(DatosIngresoInvalidosException.class, () -> Lote.crearNuevo(
                1, "LOT-1", null, LocalDate.of(2027, 8, 31), -5, null, null, HOY
        ));
    }

    @Test
    void deberiaRechazarPrecioNegativo() {
        assertThrows(DatosIngresoInvalidosException.class, () -> Lote.crearNuevo(
                1, "LOT-1", null, LocalDate.of(2027, 8, 31), 10,
                new BigDecimal("-1.00"), null, HOY
        ));
    }

    @Test
    void deberiaAcumularCantidadIncrementandoCantidadInicialYActual() {
        Lote lote = Lote.reconstruir(
                5, 1, "LOT-1", null, LocalDate.of(2027, 8, 31),
                100, 80, null, new BigDecimal("12.50"), null
        );

        Lote actualizado = lote.incrementarCantidad(15);

        assertEquals(5, actualizado.getIdLote());
        assertEquals(115, actualizado.getCantidadInicial());
        assertEquals(95, actualizado.getCantidadActual());
    }

    @Test
    void deberiaDetectarLoteVencido() {
        Lote lote = Lote.reconstruir(
                5, 1, "LOT-1", null, LocalDate.of(2026, 11, 27),
                10, 10, null, null, null
        );

        assertTrue(lote.estaVencido(HOY));
        assertFalse(lote.estaVencido(LocalDate.of(2026, 11, 26)));
    }
}
