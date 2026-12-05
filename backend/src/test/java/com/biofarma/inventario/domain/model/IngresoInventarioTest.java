package com.biofarma.inventario.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.biofarma.inventario.domain.exception.DatosIngresoInvalidosException;
import org.junit.jupiter.api.Test;

class IngresoInventarioTest {

    @Test
    void deberiaRegistrarIngresoValidoConFaltantesInformativos() {
        IngresoInventario ingreso = IngresoInventario.registrar(
                1, 10, 7, 20, 3, "  Faltaron 3 unidades del proveedor  "
        );

        assertNull(ingreso.getIdIngreso());
        assertEquals(1, ingreso.getIdProducto());
        assertEquals(10, ingreso.getIdLote());
        assertEquals(7, ingreso.getIdUsuario());
        assertEquals(20, ingreso.getCantidadRecibida());
        assertEquals(3, ingreso.getCantidadFaltante());
        assertEquals("Faltaron 3 unidades del proveedor", ingreso.getObservacionFaltantes());
    }

    @Test
    void deberiaRechazarCantidadRecibidaMenorOIgualACero() {
        assertThrows(DatosIngresoInvalidosException.class, () -> IngresoInventario.registrar(
                1, 10, 7, 0, null, null
        ));
        assertThrows(DatosIngresoInvalidosException.class, () -> IngresoInventario.registrar(
                1, 10, 7, -2, null, null
        ));
    }

    @Test
    void deberiaRechazarCantidadFaltanteNegativa() {
        assertThrows(DatosIngresoInvalidosException.class, () -> IngresoInventario.registrar(
                1, 10, 7, 20, -1, "Incidencia"
        ));
    }

    @Test
    void deberiaRechazarObservacionMayorA255Caracteres() {
        assertThrows(DatosIngresoInvalidosException.class, () -> IngresoInventario.registrar(
                1, 10, 7, 20, 1, "X".repeat(256)
        ));
    }

    @Test
    void deberiaRechazarIdentificadoresNulos() {
        assertThrows(DatosIngresoInvalidosException.class, () -> IngresoInventario.registrar(
                null, 10, 7, 20, null, null
        ));
        assertThrows(DatosIngresoInvalidosException.class, () -> IngresoInventario.registrar(
                1, null, 7, 20, null, null
        ));
        assertThrows(DatosIngresoInvalidosException.class, () -> IngresoInventario.registrar(
                1, 10, null, 20, null, null
        ));
    }

    @Test
    void deberiaExigirObservacionCuandoExistenUnidadesFaltantes() {
        assertThrows(DatosIngresoInvalidosException.class, () -> IngresoInventario.registrar(
                1, 10, 7, 20, 2, "   "
        ));
        assertThrows(DatosIngresoInvalidosException.class, () -> IngresoInventario.registrar(
                1, 10, 7, 20, 1, null
        ));

        IngresoInventario sinFaltantes = IngresoInventario.registrar(1, 10, 7, 20, 0, null);
        assertEquals(0, sinFaltantes.getCantidadFaltante());
        assertNull(sinFaltantes.getObservacionFaltantes());
    }
}
