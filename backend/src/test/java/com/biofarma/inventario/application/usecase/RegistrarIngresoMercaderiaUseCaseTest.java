package com.biofarma.inventario.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.biofarma.inventario.application.dto.IngresoInventarioResponse;
import com.biofarma.inventario.application.dto.RegistrarIngresoRequest;
import com.biofarma.inventario.application.mapper.IngresoInventarioMapper;
import com.biofarma.inventario.domain.exception.DatosIngresoInvalidosException;
import com.biofarma.inventario.domain.exception.LoteDuplicadoException;
import com.biofarma.inventario.domain.exception.MedicamentoInactivoException;
import com.biofarma.inventario.domain.exception.MedicamentoNoEncontradoException;
import com.biofarma.inventario.domain.model.AuthenticatedUser;
import com.biofarma.inventario.domain.model.IngresoInventario;
import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.model.Medicamento;
import com.biofarma.inventario.domain.model.RolNombre;
import com.biofarma.inventario.domain.repository.IngresoInventarioRepository;
import com.biofarma.inventario.domain.repository.LoteRepository;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import com.biofarma.inventario.domain.repository.StockInventarioRepository;
import com.biofarma.inventario.domain.service.AuthenticatedUserProvider;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RegistrarIngresoMercaderiaUseCaseTest {

    @Mock
    private MedicamentoRepository medicamentoRepository;

    @Mock
    private LoteRepository loteRepository;

    @Mock
    private IngresoInventarioRepository ingresoInventarioRepository;

    @Mock
    private StockInventarioRepository stockInventarioRepository;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    private RegistrarIngresoMercaderiaUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new RegistrarIngresoMercaderiaUseCase(
                medicamentoRepository,
                loteRepository,
                ingresoInventarioRepository,
                stockInventarioRepository,
                authenticatedUserProvider,
                new IngresoInventarioMapper()
        );
    }

    @Test
    void ca01_deberiaIncrementarStockSoloConLaCantidadEnBuenEstadoSinSumarFaltantes() {
        RegistrarIngresoRequest request = request(5, 2);
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(7, "admin", RolNombre.ADMINISTRADORA));
        when(medicamentoRepository.findById(1)).thenReturn(Optional.of(medicamento(true)));
        when(loteRepository.buscarPorNumeroLote("LOT-2027-A")).thenReturn(Optional.empty());
        when(loteRepository.save(any(Lote.class))).thenAnswer(invocation -> {
            Lote lote = invocation.getArgument(0);
            return Lote.reconstruir(
                    10, lote.getIdProducto(), lote.getNumeroLote(), lote.getRegistroSanitario(),
                    lote.getFechaVencimiento(), lote.getCantidadInicial(), lote.getCantidadActual(),
                    lote.getPrecioCompra(), lote.getPrecioVenta(), lote.getFechaIngreso()
            );
        });
        when(ingresoInventarioRepository.save(any(IngresoInventario.class))).thenAnswer(invocation -> {
            IngresoInventario ingreso = invocation.getArgument(0);
            return IngresoInventario.reconstruir(
                    99, ingreso.getIdProducto(), ingreso.getIdLote(), ingreso.getIdUsuario(),
                    ingreso.getCantidadRecibida(), ingreso.getCantidadFaltante(),
                    ingreso.getObservacionFaltantes(), ingreso.getFechaIngreso()
            );
        });
        when(stockInventarioRepository.incrementarStock(1, 5)).thenReturn(1);
        when(stockInventarioRepository.obtenerStockActual(1)).thenReturn(25);

        IngresoInventarioResponse response = useCase.ejecutar(request);

        assertEquals(99, response.idIngreso());
        assertEquals("MED-001", response.codigoProducto());
        assertEquals("LOT-2027-A", response.numeroLote());
        assertEquals(5, response.cantidadIngresada());
        assertEquals(2, response.cantidadFaltante());
        assertEquals("Faltaron 2 unidades", response.observacion());
        assertEquals("admin", response.usuarioRegistro());
        assertEquals(25, response.stockActualResultante());

        verify(stockInventarioRepository).incrementarStock(1, 5);
        verify(stockInventarioRepository, never()).incrementarStock(1, 7);
    }

    @Test
    void ca04_deberiaRegistrarElUsuarioResponsableDesdeElTokenYNoDesdeElCliente() {
        RegistrarIngresoRequest request = request(5, 0);
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(42, "admin", RolNombre.ADMINISTRADORA));
        when(medicamentoRepository.findById(1)).thenReturn(Optional.of(medicamento(true)));
        when(loteRepository.buscarPorNumeroLote("LOT-2027-A")).thenReturn(Optional.empty());
        when(loteRepository.save(any(Lote.class))).thenAnswer(invocation -> {
            Lote lote = invocation.getArgument(0);
            return Lote.reconstruir(
                    10, lote.getIdProducto(), lote.getNumeroLote(), lote.getRegistroSanitario(),
                    lote.getFechaVencimiento(), lote.getCantidadInicial(), lote.getCantidadActual(),
                    lote.getPrecioCompra(), lote.getPrecioVenta(), lote.getFechaIngreso()
            );
        });
        when(ingresoInventarioRepository.save(any(IngresoInventario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(stockInventarioRepository.incrementarStock(1, 5)).thenReturn(1);
        when(stockInventarioRepository.obtenerStockActual(1)).thenReturn(15);

        useCase.ejecutar(request);

        ArgumentCaptor<IngresoInventario> captor = ArgumentCaptor.forClass(IngresoInventario.class);
        verify(ingresoInventarioRepository).save(captor.capture());
        assertEquals(42, captor.getValue().getIdUsuario());
    }

    @Test
    void ca01_deberiaRechazarMedicamentoInactivo() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(7, "admin", RolNombre.ADMINISTRADORA));
        when(medicamentoRepository.findById(1)).thenReturn(Optional.of(medicamento(false)));

        assertThrows(MedicamentoInactivoException.class, () -> useCase.ejecutar(request(5, 0)));

        verifyNoInteractions(loteRepository, ingresoInventarioRepository, stockInventarioRepository);
    }

    @Test
    void ca01_deberiaRechazarMedicamentoInexistente() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(7, "admin", RolNombre.ADMINISTRADORA));
        when(medicamentoRepository.findById(1)).thenReturn(Optional.empty());

        assertThrows(MedicamentoNoEncontradoException.class, () -> useCase.ejecutar(request(5, 0)));
    }

    @Test
    void ca03_deberiaRechazarNumeroDeLoteRegistradoParaOtroMedicamento() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(7, "admin", RolNombre.ADMINISTRADORA));
        when(medicamentoRepository.findById(1)).thenReturn(Optional.of(medicamento(true)));
        when(loteRepository.buscarPorNumeroLote("LOT-2027-A"))
                .thenReturn(Optional.of(loteExistente(2, LocalDate.now().plusMonths(6), 100, 80)));

        assertThrows(LoteDuplicadoException.class, () -> useCase.ejecutar(request(5, 0)));

        verify(loteRepository, never()).save(any(Lote.class));
    }

    @Test
    void ca03_deberiaAcumularCantidadEnUnLoteExistenteDelMismoMedicamento() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(7, "admin", RolNombre.ADMINISTRADORA));
        when(medicamentoRepository.findById(1)).thenReturn(Optional.of(medicamento(true)));
        when(loteRepository.buscarPorNumeroLote("LOT-2027-A"))
                .thenReturn(Optional.of(loteExistente(1, LocalDate.now().plusMonths(6), 100, 80)));
        when(loteRepository.save(any(Lote.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(ingresoInventarioRepository.save(any(IngresoInventario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(stockInventarioRepository.incrementarStock(1, 5)).thenReturn(1);
        when(stockInventarioRepository.obtenerStockActual(1)).thenReturn(85);

        useCase.ejecutar(request(5, 0));

        ArgumentCaptor<Lote> captor = ArgumentCaptor.forClass(Lote.class);
        verify(loteRepository).save(captor.capture());
        assertEquals(100, captor.getValue().getCantidadInicial());
        assertEquals(85, captor.getValue().getCantidadActual());
    }

    @Test
    void ca03_deberiaRechazarLoteExistenteVencido() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(7, "admin", RolNombre.ADMINISTRADORA));
        when(medicamentoRepository.findById(1)).thenReturn(Optional.of(medicamento(true)));
        when(loteRepository.buscarPorNumeroLote("LOT-2027-A"))
                .thenReturn(Optional.of(loteExistente(1, LocalDate.now().minusDays(1), 100, 80)));

        assertThrows(DatosIngresoInvalidosException.class, () -> useCase.ejecutar(request(5, 0)));
        verify(loteRepository, never()).save(any(Lote.class));
    }

    @Test
    void ca03_deberiaRechazarFechaDeVencimientoNoPosteriorALaFechaActual() {
        RegistrarIngresoRequest request = new RegistrarIngresoRequest(
                1, "LOT-2027-A", 5, LocalDate.now(), 0, null
        );
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(7, "admin", RolNombre.ADMINISTRADORA));
        when(medicamentoRepository.findById(1)).thenReturn(Optional.of(medicamento(true)));
        when(loteRepository.buscarPorNumeroLote("LOT-2027-A")).thenReturn(Optional.empty());

        assertThrows(DatosIngresoInvalidosException.class, () -> useCase.ejecutar(request));
        verify(loteRepository, never()).save(any(Lote.class));
    }

    @Test
    void ca05_siFallaElRegistroDelIngresoNoDeberiaIncrementarElStock() {
        when(authenticatedUserProvider.obtenerUsuarioAutenticado())
                .thenReturn(new AuthenticatedUser(7, "admin", RolNombre.ADMINISTRADORA));
        when(medicamentoRepository.findById(1)).thenReturn(Optional.of(medicamento(true)));
        when(loteRepository.buscarPorNumeroLote("LOT-2027-A")).thenReturn(Optional.empty());
        when(loteRepository.save(any(Lote.class))).thenAnswer(invocation -> {
            Lote lote = invocation.getArgument(0);
            return Lote.reconstruir(
                    10, lote.getIdProducto(), lote.getNumeroLote(), lote.getRegistroSanitario(),
                    lote.getFechaVencimiento(), lote.getCantidadInicial(), lote.getCantidadActual(),
                    lote.getPrecioCompra(), lote.getPrecioVenta(), lote.getFechaIngreso()
            );
        });
        when(ingresoInventarioRepository.save(any(IngresoInventario.class)))
                .thenThrow(new IllegalStateException("Fallo simulado de persistencia"));

        assertThrows(IllegalStateException.class, () -> useCase.ejecutar(request(5, 0)));

        verify(stockInventarioRepository, never()).incrementarStock(anyInt(), anyInt());
        verify(stockInventarioRepository, never()).obtenerStockActual(anyInt());
    }

    private RegistrarIngresoRequest request(int cantidadBuenEstado, int cantidadFaltante) {
        return new RegistrarIngresoRequest(
                1,
                "LOT-2027-A",
                cantidadBuenEstado,
                LocalDate.now().plusMonths(8),
                cantidadFaltante,
                "Faltaron " + cantidadFaltante + " unidades"
        );
    }

    private Medicamento medicamento(boolean activo) {
        return Medicamento.reconstruir(
                1, "MED-001", "Paracetamol 500mg", "Paracetamol", "Caja x 20 tabletas",
                "Genfar", new BigDecimal("12.50"), 10, false, activo, LocalDateTime.now()
        );
    }

    private Lote loteExistente(Integer idProducto, LocalDate fechaVencimiento, int cantidadInicial, int cantidadActual) {
        return Lote.reconstruir(
                10, idProducto, "LOT-2027-A", null, fechaVencimiento,
                cantidadInicial, cantidadActual, null, new BigDecimal("12.50"), LocalDateTime.now()
        );
    }
}
