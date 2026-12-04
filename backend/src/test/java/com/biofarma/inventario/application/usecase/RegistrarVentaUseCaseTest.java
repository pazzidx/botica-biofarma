package com.biofarma.inventario.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.biofarma.inventario.application.dto.RegistrarVentaRequest;
import com.biofarma.inventario.application.dto.VentaDetalleResponse;
import com.biofarma.inventario.application.mapper.VentaMapper;
import com.biofarma.inventario.domain.exception.DatosVentaInvalidosException;
import com.biofarma.inventario.domain.exception.MedicamentoNoEncontradoException;
import com.biofarma.inventario.domain.exception.StockInsuficienteException;
import com.biofarma.inventario.domain.model.AuthenticatedUser;
import com.biofarma.inventario.domain.model.DetalleVenta;
import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.model.Medicamento;
import com.biofarma.inventario.domain.model.RolNombre;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.LoteRepository;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import com.biofarma.inventario.domain.repository.StockInventarioRepository;
import com.biofarma.inventario.domain.repository.VentaRepository;
import com.biofarma.inventario.domain.service.AuthenticatedUserProvider;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas UNITARIAS de {@link RegistrarVentaUseCase} (Fase 2, hallazgo H-13).
 *
 * <p>Naturaleza: pruebas de caracterizacion/regresion escritas DESPUES de la implementacion; no son
 * evidencia de Test-First. Todos los puertos (repositorios y proveedor de usuario) son dobles de Mockito.
 *
 * <p>Alcance y limites: estas pruebas verifican la logica del caso de uso y sus interacciones con los puertos.
 * NO demuestran por si solas la atomicidad/rollback de la transaccion, el bloqueo pesimista ni la seguridad
 * ante concurrencia, ni que el repositorio excluya lotes vencidos u ordene por FEFO: eso depende de
 * {@code @Transactional} y de las consultas JPA y se verifica en {@code RegistrarVentaIntegrationTest}.
 */
@ExtendWith(MockitoExtension.class)
class RegistrarVentaUseCaseTest {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final AuthenticatedUser TRABAJADORA =
            new AuthenticatedUser(7, "trab01", RolNombre.TRABAJADORA);

    @Mock
    private MedicamentoRepository medicamentos;
    @Mock
    private LoteRepository lotes;
    @Mock
    private StockInventarioRepository inventario;
    @Mock
    private VentaRepository ventas;
    @Mock
    private AuthenticatedUserProvider autenticacion;

    private RegistrarVentaUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new RegistrarVentaUseCase(medicamentos, lotes, inventario, ventas, autenticacion, new VentaMapper());
    }

    // ------------------------------------------------------------------ helpers

    private static Medicamento medicamento(int id, String nombre, String precio, boolean requiereReceta, boolean activo) {
        return Medicamento.reconstruir(id, "COD-" + id, nombre, "Principio " + id, "Caja", "Lab",
                new BigDecimal(precio), 5, requiereReceta, activo, LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    private static Lote lote(int idLote, int idProducto, String numero, int diasParaVencer, int cantidad) {
        // precioVenta del lote deliberadamente distinto de los precios de medicamento usados en las pruebas
        return Lote.reconstruir(idLote, idProducto, numero, "RS-1", LocalDate.now(ZONA_LIMA).plusDays(diasParaVencer),
                cantidad, cantidad, new BigDecimal("1.00"), new BigDecimal("99.99"), LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    private static RegistrarVentaRequest.Item item(int idProducto, String cantidad) {
        return new RegistrarVentaRequest.Item(idProducto, new BigDecimal(cantidad));
    }

    private static RegistrarVentaRequest request(RegistrarVentaRequest.Item... items) {
        return new RegistrarVentaRequest(List.of(items), null, null);
    }

    private void stubUsuarioAutenticado() {
        when(autenticacion.obtenerUsuarioAutenticado()).thenReturn(TRABAJADORA);
    }

    /** Prepara el camino exitoso de un medicamento: lotes FEFO, catalogo, stock y descuento atomico. */
    private void stubDescuentoExitoso(Medicamento med, List<Lote> vigentes, int stockInventario, int cantidad) {
        when(lotes.listarVigentesFefo(eq(med.getIdProducto()), any(LocalDate.class))).thenReturn(vigentes);
        when(medicamentos.findById(med.getIdProducto())).thenReturn(Optional.of(med));
        when(inventario.obtenerStockActual(med.getIdProducto())).thenReturn(stockInventario);
        when(inventario.decrementarStock(med.getIdProducto(), cantidad)).thenReturn(1);
    }

    private void stubGuardarEcoVenta() {
        when(ventas.guardar(any(Venta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    private Venta ventaGuardada() {
        ArgumentCaptor<Venta> captor = ArgumentCaptor.forClass(Venta.class);
        verify(ventas).guardar(captor.capture());
        return captor.getValue();
    }

    private static void assertImporte(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real),
                "Se esperaba " + esperado + " pero fue " + real);
    }

    // ------------------------------------------------------------------ registro exitoso

    @Test
    void registraVentaExitosaConCabeceraDetalleYRespuestaCompleta() {
        Medicamento med = medicamento(10, "Paracetamol 500mg", "12.50", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(med, List.of(lote(100, 10, "L-001", 90, 20)), 20, 3);
        stubGuardarEcoVenta();

        LocalDateTime antes = LocalDateTime.now(ZONA_LIMA);
        VentaDetalleResponse respuesta = useCase.ejecutar(request(item(10, "3")));
        LocalDateTime despues = LocalDateTime.now(ZONA_LIMA);

        Venta venta = ventaGuardada();
        assertEquals("COMPLETADA", venta.getEstado());
        assertNull(venta.getIdVenta());
        assertNull(venta.getConstanciaReceta());
        assertFalse(venta.getFechaVenta().isBefore(antes));
        assertFalse(venta.getFechaVenta().isAfter(despues));
        assertEquals(1, venta.getDetalles().size());

        DetalleVenta detalle = venta.getDetalles().get(0);
        assertEquals(100, detalle.getIdLote());
        assertEquals("Paracetamol 500mg", detalle.getNombreProducto());
        assertEquals("L-001", detalle.getNumeroLote());
        assertEquals(3, detalle.getCantidad());

        assertEquals("COMPLETADA", respuesta.estado());
        assertEquals(venta.getNumeroTicket(), respuesta.numeroTicket());
        assertImporte("37.50", respuesta.total());
        assertEquals(1, respuesta.detalles().size());
    }

    @Test
    void generaNumeroDeTicketConFormatoYDistintoEnCadaVenta() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        when(lotes.listarVigentesFefo(eq(10), any(LocalDate.class)))
                .thenReturn(List.of(lote(100, 10, "L-001", 90, 20)));
        when(medicamentos.findById(10)).thenReturn(Optional.of(med));
        when(inventario.obtenerStockActual(10)).thenReturn(20);
        when(inventario.decrementarStock(10, 1)).thenReturn(1);
        stubGuardarEcoVenta();

        useCase.ejecutar(request(item(10, "1")));
        useCase.ejecutar(request(item(10, "1")));

        ArgumentCaptor<Venta> captor = ArgumentCaptor.forClass(Venta.class);
        verify(ventas, times(2)).guardar(captor.capture());
        String primero = captor.getAllValues().get(0).getNumeroTicket();
        String segundo = captor.getAllValues().get(1).getNumeroTicket();
        // 16 bytes en Base64 URL sin relleno = 22 caracteres
        assertTrue(primero.matches("^V-[A-Za-z0-9_-]{22}$"), "Formato inesperado: " + primero);
        assertTrue(segundo.matches("^V-[A-Za-z0-9_-]{22}$"), "Formato inesperado: " + segundo);
        assertFalse(primero.equals(segundo));
    }

    // ------------------------------------------------------------------ usuario autenticado

    @Test
    void identificaAlResponsableConElUsuarioAutenticadoYNoConDatosDelRequest() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(med, List.of(lote(100, 10, "L-001", 90, 5)), 5, 1);
        stubGuardarEcoVenta();

        useCase.ejecutar(request(item(10, "1")));

        Venta venta = ventaGuardada();
        assertEquals(7, venta.getIdUsuario());
        assertEquals("trab01", venta.getCodigoUsuario());
        verify(autenticacion, times(1)).obtenerUsuarioAutenticado();
    }

    // ------------------------------------------------------------------ importes

    @Test
    void calculaSubtotalesConElPrecioDelMedicamentoYNoElDelLote() {
        Medicamento med = medicamento(10, "Paracetamol", "12.50", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(med, List.of(lote(100, 10, "L-001", 90, 20)), 20, 4);
        stubGuardarEcoVenta();

        useCase.ejecutar(request(item(10, "4")));

        DetalleVenta detalle = ventaGuardada().getDetalles().get(0);
        assertImporte("12.50", detalle.getPrecioUnitario());
        assertImporte("50.00", detalle.getSubtotal());
    }

    @Test
    void calculaTotalComoSumaDeSubtotalesConVariosMedicamentos() {
        Medicamento a = medicamento(10, "Paracetamol", "12.50", false, true);
        Medicamento b = medicamento(20, "Ibuprofeno", "3.20", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(a, List.of(lote(100, 10, "L-A", 90, 10)), 10, 2);
        stubDescuentoExitoso(b, List.of(lote(200, 20, "L-B", 60, 10)), 10, 5);
        stubGuardarEcoVenta();

        VentaDetalleResponse respuesta = useCase.ejecutar(request(item(10, "2"), item(20, "5")));

        Venta venta = ventaGuardada();
        assertEquals(2, venta.getDetalles().size());
        assertImporte("25.00", venta.getDetalles().get(0).getSubtotal());
        assertImporte("16.00", venta.getDetalles().get(1).getSubtotal());
        assertImporte("41.00", venta.getTotal());
        assertImporte("41.00", respuesta.total());
        assertEquals(7, venta.getCantidadItems());
    }

    @Test
    void aceptaUnTotalExactamenteIgualAlMaximoPermitido() {
        Medicamento med = medicamento(10, "Producto caro", "99999999.99", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(med, List.of(lote(100, 10, "L-001", 90, 5)), 5, 1);
        stubGuardarEcoVenta();

        useCase.ejecutar(request(item(10, "1")));

        assertImporte("99999999.99", ventaGuardada().getTotal());
    }

    @Test
    void rechazaUnTotalQueSuperaElMaximoYNoGuardaLaVenta() {
        Medicamento med = medicamento(10, "Producto caro", "50000000.00", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(med, List.of(lote(100, 10, "L-001", 90, 5)), 5, 2);

        DatosVentaInvalidosException ex = assertThrows(DatosVentaInvalidosException.class,
                () -> useCase.ejecutar(request(item(10, "2"))));

        assertEquals("El total supera el importe máximo de una venta.", ex.getMessage());
        verify(ventas, never()).guardar(any(Venta.class));
    }

    // ------------------------------------------------------------------ carrito

    @Test
    void sumaLasCantidadesDeUnMismoMedicamentoRepetidoEnElCarrito() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(med, List.of(lote(100, 10, "L-001", 90, 20)), 20, 5);
        stubGuardarEcoVenta();

        useCase.ejecutar(request(item(10, "2"), item(10, "3")));

        verify(inventario, times(1)).decrementarStock(10, 5);
        verify(inventario, never()).decrementarStock(10, 2);
        verify(inventario, never()).decrementarStock(10, 3);
        assertEquals(5, ventaGuardada().getCantidadItems());
    }

    @Test
    void procesaLosMedicamentosEnOrdenAscendenteDeIdentificador() {
        Medicamento a = medicamento(10, "Paracetamol", "10.00", false, true);
        Medicamento b = medicamento(20, "Ibuprofeno", "5.00", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(a, List.of(lote(100, 10, "L-A", 90, 10)), 10, 1);
        stubDescuentoExitoso(b, List.of(lote(200, 20, "L-B", 60, 10)), 10, 1);
        stubGuardarEcoVenta();

        // El carrito llega con el id mayor primero
        useCase.ejecutar(request(item(20, "1"), item(10, "1")));

        InOrder orden = inOrder(inventario);
        orden.verify(inventario).decrementarStock(10, 1);
        orden.verify(inventario).decrementarStock(20, 1);
        assertEquals("Paracetamol", ventaGuardada().getDetalles().get(0).getNombreProducto());
    }

    // ------------------------------------------------------------------ inventario y lotes

    @Test
    void descuentaElStockDelInventarioConLaCantidadTotalSolicitada() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(med, List.of(lote(100, 10, "L-001", 90, 20)), 20, 6);
        stubGuardarEcoVenta();

        useCase.ejecutar(request(item(10, "6")));

        verify(inventario).decrementarStock(10, 6);
    }

    @Test
    void consultaLosLotesVigentesConLaFechaActualDeLima() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(med, List.of(lote(100, 10, "L-001", 90, 20)), 20, 1);
        stubGuardarEcoVenta();

        LocalDate antes = LocalDate.now(ZONA_LIMA);
        useCase.ejecutar(request(item(10, "1")));
        LocalDate despues = LocalDate.now(ZONA_LIMA);

        ArgumentCaptor<LocalDate> fecha = ArgumentCaptor.forClass(LocalDate.class);
        verify(lotes).listarVigentesFefo(eq(10), fecha.capture());
        // La exclusion efectiva de lotes vencidos la realiza el repositorio (verificada en integracion);
        // aqui solo se comprueba que el caso de uso entrega la fecha de referencia correcta.
        assertFalse(fecha.getValue().isBefore(antes));
        assertFalse(fecha.getValue().isAfter(despues));
    }

    @Test
    void consumeLosLotesEnElOrdenEntregadoPorElRepositorioYGeneraUnDetallePorLote() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        Lote proximoAVencer = lote(100, 10, "L-VENCE-PRIMERO", 10, 3);
        Lote posterior = lote(101, 10, "L-VENCE-DESPUES", 200, 5);
        stubUsuarioAutenticado();
        // El repositorio devuelve la lista ya ordenada por FEFO; el caso de uso no la reordena.
        stubDescuentoExitoso(med, List.of(proximoAVencer, posterior), 8, 6);
        stubGuardarEcoVenta();

        useCase.ejecutar(request(item(10, "6")));

        ArgumentCaptor<Lote> guardados = ArgumentCaptor.forClass(Lote.class);
        verify(lotes, times(2)).save(guardados.capture());
        assertEquals(100, guardados.getAllValues().get(0).getIdLote());
        assertEquals(0, guardados.getAllValues().get(0).getCantidadActual());
        assertEquals(101, guardados.getAllValues().get(1).getIdLote());
        assertEquals(2, guardados.getAllValues().get(1).getCantidadActual());

        List<DetalleVenta> detalles = ventaGuardada().getDetalles();
        assertEquals(2, detalles.size());
        assertEquals("L-VENCE-PRIMERO", detalles.get(0).getNumeroLote());
        assertEquals(3, detalles.get(0).getCantidad());
        assertImporte("30.00", detalles.get(0).getSubtotal());
        assertEquals("L-VENCE-DESPUES", detalles.get(1).getNumeroLote());
        assertEquals(3, detalles.get(1).getCantidad());
        assertImporte("30.00", detalles.get(1).getSubtotal());
    }

    @Test
    void noTocaLotesPosterioresCuandoElPrimeroCubreLaCantidad() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(med, List.of(lote(100, 10, "L-1", 10, 10), lote(101, 10, "L-2", 20, 10)), 20, 4);
        stubGuardarEcoVenta();

        useCase.ejecutar(request(item(10, "4")));

        ArgumentCaptor<Lote> guardados = ArgumentCaptor.forClass(Lote.class);
        verify(lotes, times(1)).save(guardados.capture());
        assertEquals(100, guardados.getValue().getIdLote());
        assertEquals(6, guardados.getValue().getCantidadActual());
        assertEquals(1, ventaGuardada().getDetalles().size());
    }

    // ------------------------------------------------------------------ stock insuficiente

    @Test
    void lanzaStockInsuficienteCuandoLaCantidadSuperaElStockDelInventario() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        when(lotes.listarVigentesFefo(eq(10), any(LocalDate.class)))
                .thenReturn(List.of(lote(100, 10, "L-001", 90, 50)));
        when(medicamentos.findById(10)).thenReturn(Optional.of(med));
        when(inventario.obtenerStockActual(10)).thenReturn(4);

        StockInsuficienteException ex = assertThrows(StockInsuficienteException.class,
                () -> useCase.ejecutar(request(item(10, "5"))));

        assertEquals(4, ex.getDisponible());
        assertTrue(ex.getMessage().contains("Paracetamol"));
        verify(inventario, never()).decrementarStock(anyInt(), anyInt());
        verify(lotes, never()).save(any(Lote.class));
        verify(ventas, never()).guardar(any(Venta.class));
    }

    @Test
    void usaElMenorEntreStockDeInventarioYStockDeLotesVigentesComoDisponible() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        // Inventario indica 100 pero solo hay 3 unidades en lotes vigentes (p. ej. el resto esta vencido)
        when(lotes.listarVigentesFefo(eq(10), any(LocalDate.class)))
                .thenReturn(List.of(lote(100, 10, "L-001", 90, 3)));
        when(medicamentos.findById(10)).thenReturn(Optional.of(med));
        when(inventario.obtenerStockActual(10)).thenReturn(100);

        StockInsuficienteException ex = assertThrows(StockInsuficienteException.class,
                () -> useCase.ejecutar(request(item(10, "4"))));

        assertEquals(3, ex.getDisponible());
        verify(inventario, never()).decrementarStock(anyInt(), anyInt());
        verify(ventas, never()).guardar(any(Venta.class));
    }

    @Test
    void sinLotesVigentesNoSePuedeVenderAunqueElInventarioTengaStock() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        when(lotes.listarVigentesFefo(eq(10), any(LocalDate.class))).thenReturn(List.of());
        when(medicamentos.findById(10)).thenReturn(Optional.of(med));
        when(inventario.obtenerStockActual(10)).thenReturn(50);

        StockInsuficienteException ex = assertThrows(StockInsuficienteException.class,
                () -> useCase.ejecutar(request(item(10, "1"))));

        assertEquals(0, ex.getDisponible());
    }

    @Test
    void permiteVenderExactamenteElStockDisponible() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(med, List.of(lote(100, 10, "L-001", 90, 5)), 5, 5);
        stubGuardarEcoVenta();

        useCase.ejecutar(request(item(10, "5")));

        verify(inventario).decrementarStock(10, 5);
        assertEquals(5, ventaGuardada().getCantidadItems());
    }

    @Test
    void siFallaElDescuentoAtomicoInformaElSaldoActualYNoGuardaLaVenta() {
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        when(lotes.listarVigentesFefo(eq(10), any(LocalDate.class)))
                .thenReturn(List.of(lote(100, 10, "L-001", 90, 10)));
        when(medicamentos.findById(10)).thenReturn(Optional.of(med));
        // Primera lectura (validacion previa): 10; segunda (tras el fallo): otra venta dejo solo 2
        when(inventario.obtenerStockActual(10)).thenReturn(10, 2);
        when(inventario.decrementarStock(10, 5)).thenReturn(0);

        StockInsuficienteException ex = assertThrows(StockInsuficienteException.class,
                () -> useCase.ejecutar(request(item(10, "5"))));

        assertEquals(2, ex.getDisponible());
        verify(lotes, never()).save(any(Lote.class));
        verify(ventas, never()).guardar(any(Venta.class));
    }

    @Test
    void siFallaElDescuentoPorqueElMedicamentoSeDesactivoLoReportaComoInactivo() {
        Medicamento activo = medicamento(10, "Paracetamol", "10.00", false, true);
        Medicamento desactivado = medicamento(10, "Paracetamol", "10.00", false, false);
        stubUsuarioAutenticado();
        when(lotes.listarVigentesFefo(eq(10), any(LocalDate.class)))
                .thenReturn(List.of(lote(100, 10, "L-001", 90, 10)));
        when(medicamentos.findById(10)).thenReturn(Optional.of(activo), Optional.of(desactivado));
        when(inventario.obtenerStockActual(10)).thenReturn(10);
        when(inventario.decrementarStock(10, 5)).thenReturn(0);

        DatosVentaInvalidosException ex = assertThrows(DatosVentaInvalidosException.class,
                () -> useCase.ejecutar(request(item(10, "5"))));

        assertEquals("El medicamento Paracetamol está inactivo.", ex.getMessage());
        verify(ventas, never()).guardar(any(Venta.class));
    }

    @Test
    void siUnSegundoMedicamentoNoTieneStockLaExcepcionSePropagaYNoSeGuardaLaVenta() {
        Medicamento a = medicamento(10, "Paracetamol", "10.00", false, true);
        Medicamento b = medicamento(20, "Ibuprofeno", "5.00", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(a, List.of(lote(100, 10, "L-A", 90, 10)), 10, 1);
        when(lotes.listarVigentesFefo(eq(20), any(LocalDate.class)))
                .thenReturn(List.of(lote(200, 20, "L-B", 60, 1)));
        when(medicamentos.findById(20)).thenReturn(Optional.of(b));
        when(inventario.obtenerStockActual(20)).thenReturn(1);

        StockInsuficienteException ex = assertThrows(StockInsuficienteException.class,
                () -> useCase.ejecutar(request(item(10, "1"), item(20, "9"))));

        assertEquals(1, ex.getDisponible());
        assertTrue(ex.getMessage().contains("Ibuprofeno"));
        // A nivel unitario solo se comprueba que no se persiste la venta. La reversion del descuento
        // ya aplicado al primer medicamento depende de @Transactional y se verifica en integracion
        // (RegistrarVentaIntegrationTest#informaStockVendibleYRevierteElDescuentoDelProductoAnterior).
        verify(ventas, never()).guardar(any(Venta.class));
    }

    // ------------------------------------------------------------------ medicamento inexistente / inactivo

    @Test
    void lanzaMedicamentoNoEncontradoCuandoElIdentificadorNoExiste() {
        stubUsuarioAutenticado();
        when(lotes.listarVigentesFefo(eq(99), any(LocalDate.class))).thenReturn(List.of());
        when(medicamentos.findById(99)).thenReturn(Optional.empty());

        MedicamentoNoEncontradoException ex = assertThrows(MedicamentoNoEncontradoException.class,
                () -> useCase.ejecutar(request(item(99, "1"))));

        assertTrue(ex.getMessage().contains("99"));
        verify(inventario, never()).decrementarStock(anyInt(), anyInt());
        verify(ventas, never()).guardar(any(Venta.class));
    }

    @Test
    void rechazaUnMedicamentoInactivoSinDescontarInventario() {
        Medicamento inactivo = medicamento(10, "Paracetamol", "10.00", false, false);
        stubUsuarioAutenticado();
        when(lotes.listarVigentesFefo(eq(10), any(LocalDate.class))).thenReturn(List.of());
        when(medicamentos.findById(10)).thenReturn(Optional.of(inactivo));

        DatosVentaInvalidosException ex = assertThrows(DatosVentaInvalidosException.class,
                () -> useCase.ejecutar(request(item(10, "1"))));

        assertEquals("El medicamento Paracetamol está inactivo.", ex.getMessage());
        verify(inventario, never()).decrementarStock(anyInt(), anyInt());
        verify(lotes, never()).save(any(Lote.class));
        verify(ventas, never()).guardar(any(Venta.class));
    }

    // ------------------------------------------------------------------ cantidades invalidas

    @Test
    void rechazaCantidadCeroAntesDeConsultarInventarioOCatalogo() {
        stubUsuarioAutenticado();

        DatosVentaInvalidosException ex = assertThrows(DatosVentaInvalidosException.class,
                () -> useCase.ejecutar(request(item(10, "0"))));

        assertEquals("La cantidad debe ser mayor que cero.", ex.getMessage());
        verifyNoInteractions(medicamentos, lotes, inventario, ventas);
    }

    @Test
    void rechazaCantidadNegativa() {
        stubUsuarioAutenticado();

        DatosVentaInvalidosException ex = assertThrows(DatosVentaInvalidosException.class,
                () -> useCase.ejecutar(request(item(10, "-2"))));

        assertEquals("La cantidad debe ser mayor que cero.", ex.getMessage());
        verifyNoInteractions(medicamentos, lotes, inventario, ventas);
    }

    @Test
    void caracterizacion_unaCantidadFraccionariaLanzaArithmeticExceptionEnElCasoDeUso() {
        // Comportamiento actual: el DTO (@Digits(fraction = 0)) evita este caso en la capa REST;
        // si llegara al caso de uso, intValueExact() lanza ArithmeticException. No se modifica en esta fase.
        stubUsuarioAutenticado();

        assertThrows(ArithmeticException.class, () -> useCase.ejecutar(request(item(10, "1.5"))));

        verifyNoInteractions(medicamentos, lotes, inventario, ventas);
    }

    // ------------------------------------------------------------------ receta

    @Test
    void exigeConstanciaDeRecetaParaMedicamentosReguladosYNoDescuentaStock() {
        Medicamento regulado = medicamento(10, "Amoxicilina", "20.00", true, true);
        stubUsuarioAutenticado();
        when(lotes.listarVigentesFefo(eq(10), any(LocalDate.class)))
                .thenReturn(List.of(lote(100, 10, "L-001", 90, 10)));
        when(medicamentos.findById(10)).thenReturn(Optional.of(regulado));

        DatosVentaInvalidosException ex = assertThrows(DatosVentaInvalidosException.class,
                () -> useCase.ejecutar(new RegistrarVentaRequest(List.of(item(10, "1")), null, null)));

        assertEquals("Complete el código o número de receta y la observación de la constancia.", ex.getMessage());
        verify(inventario, never()).decrementarStock(anyInt(), anyInt());
        verify(ventas, never()).guardar(any(Venta.class));
    }

    @Test
    void rechazaConstanciaIncompletaSiFaltaLaObservacion() {
        Medicamento regulado = medicamento(10, "Amoxicilina", "20.00", true, true);
        stubUsuarioAutenticado();
        when(lotes.listarVigentesFefo(eq(10), any(LocalDate.class)))
                .thenReturn(List.of(lote(100, 10, "L-001", 90, 10)));
        when(medicamentos.findById(10)).thenReturn(Optional.of(regulado));

        assertThrows(DatosVentaInvalidosException.class,
                () -> useCase.ejecutar(new RegistrarVentaRequest(List.of(item(10, "1")), "REC-1", "   ")));

        verify(inventario, never()).decrementarStock(anyInt(), anyInt());
    }

    @Test
    void registraLaConstanciaNormalizadaCuandoHayMedicamentoRegulado() {
        Medicamento regulado = medicamento(10, "Amoxicilina", "20.00", true, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(regulado, List.of(lote(100, 10, "L-001", 90, 10)), 10, 2);
        stubGuardarEcoVenta();

        VentaDetalleResponse respuesta = useCase.ejecutar(
                new RegistrarVentaRequest(List.of(item(10, "2")), "  REC-2026-01 ", " Receta retenida "));

        Venta venta = ventaGuardada();
        assertNotNull(venta.getConstanciaReceta());
        assertEquals("REC-2026-01", venta.getConstanciaReceta().codigo());
        assertEquals("Receta retenida", venta.getConstanciaReceta().observacion());
        assertEquals("REC-2026-01", respuesta.codigoReceta());
        assertEquals("Receta retenida", respuesta.observacionReceta());
    }

    @Test
    void ignoraLosDatosDeRecetaCuandoNingunMedicamentoLaRequiere() {
        Medicamento libre = medicamento(10, "Paracetamol", "10.00", false, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(libre, List.of(lote(100, 10, "L-001", 90, 10)), 10, 1);
        stubGuardarEcoVenta();

        useCase.ejecutar(new RegistrarVentaRequest(List.of(item(10, "1")), "REC-IGNORADA", "No aplica"));

        assertNull(ventaGuardada().getConstanciaReceta());
    }

    @Test
    void carritoMixtoConUnMedicamentoReguladoRegistraUnaSolaConstanciaParaTodaLaVenta() {
        Medicamento libre = medicamento(10, "Paracetamol", "10.00", false, true);
        Medicamento regulado = medicamento(20, "Amoxicilina", "20.00", true, true);
        stubUsuarioAutenticado();
        stubDescuentoExitoso(libre, List.of(lote(100, 10, "L-A", 90, 10)), 10, 1);
        stubDescuentoExitoso(regulado, List.of(lote(200, 20, "L-B", 90, 10)), 10, 2);
        stubGuardarEcoVenta();

        VentaDetalleResponse respuesta = useCase.ejecutar(new RegistrarVentaRequest(
                List.of(item(10, "1"), item(20, "2")),
                "REC-MIX-01",
                "Receta presentada en mostrador"
        ));

        Venta venta = ventaGuardada();
        assertNotNull(venta.getConstanciaReceta());
        assertEquals("REC-MIX-01", venta.getConstanciaReceta().codigo());
        assertEquals("Receta presentada en mostrador", venta.getConstanciaReceta().observacion());
        assertEquals("REC-MIX-01", respuesta.codigoReceta());
        assertImporte("50.00", respuesta.total());
    }

    @Test
    void usaFechaYHoraExactaDelClockFijoEnAmericaLimaParaVentaYLotesFefo() {
        // 2026-12-05T03:15:00Z corresponde a 2026-12-04T22:15:00 en America/Lima (UTC-5)
        Clock relojFijo = Clock.fixed(Instant.parse("2026-12-05T03:15:00Z"), ZONA_LIMA);
        RegistrarVentaUseCase useCaseDeterministico =
                new RegistrarVentaUseCase(medicamentos, lotes, inventario, ventas, autenticacion, new VentaMapper(), relojFijo);
        Medicamento med = medicamento(10, "Paracetamol", "10.00", false, true);
        LocalDate fechaLimaEsperada = LocalDate.of(2026, 12, 4);
        stubUsuarioAutenticado();
        when(lotes.listarVigentesFefo(10, fechaLimaEsperada)).thenReturn(List.of(lote(100, 10, "L-001", 90, 10)));
        when(medicamentos.findById(10)).thenReturn(Optional.of(med));
        when(inventario.obtenerStockActual(10)).thenReturn(10);
        when(inventario.decrementarStock(10, 1)).thenReturn(1);
        stubGuardarEcoVenta();

        VentaDetalleResponse respuesta = useCaseDeterministico.ejecutar(request(item(10, "1")));

        assertEquals(LocalDateTime.of(2026, 12, 4, 22, 15, 0), respuesta.fechaVenta());
        verify(lotes).listarVigentesFefo(10, fechaLimaEsperada);
    }
}
