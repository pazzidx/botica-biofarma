package com.biofarma.inventario.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.biofarma.inventario.application.dto.TicketVentaResponse;
import com.biofarma.inventario.application.mapper.VentaMapper;
import com.biofarma.inventario.domain.exception.AccesoVentaDenegadoException;
import com.biofarma.inventario.domain.exception.VentaNoEncontradaException;
import com.biofarma.inventario.domain.model.AuthenticatedUser;
import com.biofarma.inventario.domain.model.DetalleVenta;
import com.biofarma.inventario.domain.model.RolNombre;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.VentaRepository;
import com.biofarma.inventario.domain.service.AuthenticatedUserProvider;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ObtenerTicketVentaUseCaseTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    private ObtenerTicketVentaUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ObtenerTicketVentaUseCase(ventaRepository, authenticatedUserProvider, new VentaMapper());
    }

    @Test
    void deberiaGenerarTicketParaVentaPropiaDeTrabajadora() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(2, "trab01", RolNombre.TRABAJADORA));

        Venta venta = crearVenta(10, "T-2026-0001", 2, "trab01", "Lucia Gomez");
        when(ventaRepository.buscarPorIdConDetalle(10)).thenReturn(Optional.of(venta));

        TicketVentaResponse ticket = useCase.ejecutar(10);

        assertEquals(10, ticket.idVenta());
        assertEquals("Botica Biofarma", ticket.encabezado());
        assertEquals("TICKET INTERNO DE VENTA", ticket.tipoComprobante());
        assertEquals("OP-000010", ticket.numeroOperacion());
        assertEquals("T-2026-0001", ticket.numeroTicket());
        assertEquals(LocalDateTime.of(2026, 11, 28, 10, 15), ticket.fechaHora());
        assertEquals("Lucia Gomez", ticket.trabajadoraResponsable());
        assertEquals("trab01", ticket.codigoTrabajadora());
        assertEquals("S/", ticket.simboloMoneda());
        assertEquals(3, ticket.totalUnidades());
        assertEquals(new BigDecimal("31.00"), ticket.total());
        assertEquals(2, ticket.items().size());
        assertEquals("Paracetamol 500mg", ticket.items().get(0).nombreProducto());
        assertEquals(2, ticket.items().get(0).cantidad());
        assertEquals(new BigDecimal("7.50"), ticket.items().get(0).precioUnitario());
        assertEquals(new BigDecimal("15.00"), ticket.items().get(0).subtotal());
    }

    @Test
    void deberiaPermitirAdministradoraConsultarTicketDeOtraTrabajadora() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(1, "admin", RolNombre.ADMINISTRADORA));

        Venta ventaAjena = crearVenta(11, "T-2026-0002", 3, "trab02", "Rosa Paredes");
        when(ventaRepository.buscarPorIdConDetalle(11)).thenReturn(Optional.of(ventaAjena));

        TicketVentaResponse ticket = useCase.ejecutar(11);

        assertEquals(11, ticket.idVenta());
        assertEquals("OP-000011", ticket.numeroOperacion());
        assertEquals("Rosa Paredes", ticket.trabajadoraResponsable());
    }

    @Test
    void deberiaDenegarAccesoCuandoTrabajadoraConsultaTicketDeOtraTrabajadora() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(2, "trab01", RolNombre.TRABAJADORA));

        Venta ventaAjena = crearVenta(11, "T-2026-0002", 3, "trab02", "Rosa Paredes");
        when(ventaRepository.buscarPorIdConDetalle(11)).thenReturn(Optional.of(ventaAjena));

        assertThrows(AccesoVentaDenegadoException.class, () -> useCase.ejecutar(11));
    }

    @Test
    void deberiaLanzarExcepcionCuandoVentaNoExiste() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(1, "admin", RolNombre.ADMINISTRADORA));
        when(ventaRepository.buscarPorIdConDetalle(999)).thenReturn(Optional.empty());

        assertThrows(VentaNoEncontradaException.class, () -> useCase.ejecutar(999));
    }

    @Test
    void deberiaConsultarMultiplesVecesSinDuplicarVentaNiModificarPersistencia() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(2, "trab01", RolNombre.TRABAJADORA));

        Venta venta = crearVenta(10, "T-2026-0001", 2, "trab01", "Lucia Gomez");
        when(ventaRepository.buscarPorIdConDetalle(10)).thenReturn(Optional.of(venta));

        TicketVentaResponse primera = useCase.ejecutar(10);
        TicketVentaResponse segunda = useCase.ejecutar(10);

        assertEquals(primera, segunda);
        verify(ventaRepository, times(2)).buscarPorIdConDetalle(10);
        verify(ventaRepository, never()).guardar(venta);
        verifyNoMoreInteractions(ventaRepository);
    }

    private Venta crearVenta(
            Integer idVenta,
            String numeroTicket,
            Integer idUsuario,
            String codigo,
            String nombre
    ) {
        DetalleVenta d1 = new DetalleVenta(
                1, 1, "Paracetamol 500mg", "LOT-2026-A", 2, new BigDecimal("7.50"), new BigDecimal("15.00")
        );
        DetalleVenta d2 = new DetalleVenta(
                2, 2, "Amoxicilina 500mg", "LOT-2026-B", 1, new BigDecimal("16.00"), new BigDecimal("16.00")
        );
        return new Venta(
                idVenta,
                numeroTicket,
                idUsuario,
                codigo,
                nombre,
                LocalDateTime.of(2026, 11, 28, 10, 15),
                new BigDecimal("31.00"),
                "COMPLETADA",
                List.of(d1, d2)
        );
    }
}
