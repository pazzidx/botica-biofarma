package com.biofarma.inventario.domain.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.biofarma.inventario.domain.exception.AccesoVentaDenegadoException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VentaTest {

    @Test
    @DisplayName("Debería validar propiedad y acceso según rol ADMINISTRADORA o TRABAJADORA propietaria")
    void deberiaValidarPropiedadYAccesoParaTicket() {
        Venta venta = crearVenta(15, "T-2026-0015", 2, "trab01", "Lucia Gomez");

        AuthenticatedUser duena = new AuthenticatedUser(2, "trab01", RolNombre.TRABAJADORA);
        AuthenticatedUser otraTrabajadora = new AuthenticatedUser(3, "trab02", RolNombre.TRABAJADORA);
        AuthenticatedUser administradora = new AuthenticatedUser(1, "admin", RolNombre.ADMINISTRADORA);

        assertTrue(venta.perteneceA(2));
        assertFalse(venta.perteneceA(3));
        assertFalse(venta.perteneceA(null));

        assertDoesNotThrow(() -> venta.validarAcceso(duena));
        assertDoesNotThrow(() -> venta.validarAcceso(administradora));
        assertThrows(AccesoVentaDenegadoException.class, () -> venta.validarAcceso(otraTrabajadora));
        assertThrows(AccesoVentaDenegadoException.class, () -> venta.validarAcceso(null));
    }

    @Test
    @DisplayName("Debería generar el número correlativo de operación y responsable visible del ticket")
    void deberiaGenerarNumeroCorrelativoYResponsableVisible() {
        Venta ventaConId = crearVenta(15, "V-ABC123", 2, "trab01", "Lucia Gomez");
        Venta ventaSinId = crearVenta(null, "T-TEMP-01", 2, "trab01", "   ");

        assertEquals("OP-000015", ventaConId.obtenerNumeroOperacion());
        assertEquals("T-TEMP-01", ventaSinId.obtenerNumeroOperacion());

        assertEquals("Lucia Gomez", ventaConId.obtenerResponsableVisible());
        assertEquals("trab01", ventaSinId.obtenerResponsableVisible());
    }

    private Venta crearVenta(
            Integer idVenta,
            String numeroTicket,
            Integer idUsuario,
            String codigoUsuario,
            String nombreUsuario
    ) {
        DetalleVenta detalle = new DetalleVenta(
                1, 1, "Paracetamol 500mg", "LOT-2026-A", 2, new BigDecimal("5.50"), new BigDecimal("11.00")
        );
        return new Venta(
                idVenta,
                numeroTicket,
                idUsuario,
                codigoUsuario,
                nombreUsuario,
                LocalDateTime.of(2026, 11, 28, 14, 30),
                new BigDecimal("11.00"),
                "COMPLETADA",
                List.of(detalle)
        );
    }
}
