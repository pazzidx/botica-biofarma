package com.biofarma.inventario.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.biofarma.inventario.application.dto.MedicamentoDisponibilidadResponse;
import com.biofarma.inventario.application.service.ConsultaDisponibilidadMedicamentos;
import com.biofarma.inventario.domain.exception.DatosInventarioInconsistentesException;
import com.biofarma.inventario.domain.exception.DatosMedicamentoInvalidosException;
import com.biofarma.inventario.domain.repository.LoteRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas UNITARIAS de {@link ConsultarDisponibilidadVentaUseCase} (Fase 2, hallazgo H-13).
 *
 * <p>Naturaleza: pruebas de caracterizacion/regresion escritas DESPUES de la implementacion; no son
 * evidencia de Test-First. Se utilizan dobles de Mockito para {@link ConsultarDisponibilidadMedicamentosUseCase}
 * y {@link LoteRepository}.
 *
 * <p>Alcance y limites: comprueban el cruce entre el stock consolidado devuelto por la consulta de
 * catalogo y el stock vigente en lotes retornado por el repositorio. La exclusion real de lotes vencidos
 * en SQL y el filtrado de medicamentos inactivos se verifican en pruebas de integracion.
 */
@ExtendWith(MockitoExtension.class)
class ConsultarDisponibilidadVentaUseCaseTest {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");

    @Mock
    private ConsultaDisponibilidadMedicamentos consulta;

    @Mock
    private LoteRepository lotes;

    private ConsultarDisponibilidadVentaUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ConsultarDisponibilidadVentaUseCase(consulta, lotes);
    }

    private static MedicamentoDisponibilidadResponse disponibilidad(
            int id, String codigo, String nombre, int stockActual, boolean requiereReceta) {
        boolean disponible = stockActual > 0;
        return new MedicamentoDisponibilidadResponse(
                id,
                codigo,
                nombre,
                "Principio " + id,
                "Caja x 10",
                "Lab Bio",
                new BigDecimal("15.50"),
                stockActual,
                requiereReceta,
                disponible ? "Disponible" : "Agotado",
                disponible
        );
    }

    @Test
    void retornaMedicamentoDisponibleConElMenorEntreStockCatalogoYStockDeLotesVigentes() {
        MedicamentoDisponibilidadResponse med = disponibilidad(10, "MED-010", "Paracetamol 500mg", 25, false);
        when(consulta.ejecutar("Paracetamol", null)).thenReturn(List.of(med));
        when(lotes.obtenerStockVigente(eq(List.of(10)), any(LocalDate.class))).thenReturn(Map.of(10, 12L));

        List<MedicamentoDisponibilidadResponse> resultado = useCase.ejecutar("Paracetamol");

        assertEquals(1, resultado.size());
        MedicamentoDisponibilidadResponse item = resultado.get(0);
        assertEquals(10, item.idProducto());
        assertEquals("MED-010", item.codigoProducto());
        assertEquals("Paracetamol 500mg", item.nombreComercial());
        assertEquals(new BigDecimal("15.50"), item.precioVenta());
        assertEquals(12, item.stockActual());
        assertEquals("DISPONIBLE", item.estadoDisponibilidad());
        assertTrue(item.disponible());
        assertFalse(item.requiereReceta());
    }

    @Test
    void respetaElStockDelCatalogoCuandoEsMenorQueElStockDeLotesVigentes() {
        MedicamentoDisponibilidadResponse med = disponibilidad(10, "MED-010", "Ibuprofeno 400mg", 4, false);
        when(consulta.ejecutar("Ibuprofeno", null)).thenReturn(List.of(med));
        when(lotes.obtenerStockVigente(eq(List.of(10)), any(LocalDate.class))).thenReturn(Map.of(10, 30L));

        List<MedicamentoDisponibilidadResponse> resultado = useCase.ejecutar("Ibuprofeno");

        assertEquals(1, resultado.size());
        assertEquals(4, resultado.get(0).stockActual());
        assertEquals("DISPONIBLE", resultado.get(0).estadoDisponibilidad());
        assertTrue(resultado.get(0).disponible());
    }

    @Test
    void marcaComoAgotadoCuandoNoExistenLotesVigentesAunqueCatalogoTengaStock() {
        MedicamentoDisponibilidadResponse med = disponibilidad(10, "MED-010", "Amoxicilina 500mg", 20, true);
        when(consulta.ejecutar("Amoxicilina", null)).thenReturn(List.of(med));
        // Simula ausencia de lotes vigentes (p. ej. todos los lotes existentes estan vencidos)
        when(lotes.obtenerStockVigente(eq(List.of(10)), any(LocalDate.class))).thenReturn(Map.of());

        List<MedicamentoDisponibilidadResponse> resultado = useCase.ejecutar("Amoxicilina");

        assertEquals(1, resultado.size());
        MedicamentoDisponibilidadResponse item = resultado.get(0);
        assertEquals(0, item.stockActual());
        assertEquals("AGOTADO", item.estadoDisponibilidad());
        assertFalse(item.disponible());
        assertTrue(item.requiereReceta());
    }

    @Test
    void marcaComoAgotadoCuandoElStockEnCatalogoEsCeroAunqueHayaLotes() {
        MedicamentoDisponibilidadResponse med = disponibilidad(10, "MED-010", "Loratadina", 0, false);
        when(consulta.ejecutar("Loratadina", null)).thenReturn(List.of(med));
        when(lotes.obtenerStockVigente(eq(List.of(10)), any(LocalDate.class))).thenReturn(Map.of(10, 15L));

        List<MedicamentoDisponibilidadResponse> resultado = useCase.ejecutar("Loratadina");

        assertEquals(1, resultado.size());
        assertEquals(0, resultado.get(0).stockActual());
        assertEquals("AGOTADO", resultado.get(0).estadoDisponibilidad());
        assertFalse(resultado.get(0).disponible());
    }

    @Test
    void retornaListaVaciaSinConsultarLotesCuandoNoHayMedicamentosActivosCoincidentes() {
        when(consulta.ejecutar("INEXISTENTE", null)).thenReturn(List.of());

        List<MedicamentoDisponibilidadResponse> resultado = useCase.ejecutar("INEXISTENTE");

        assertTrue(resultado.isEmpty());
        verify(consulta).ejecutar("INEXISTENTE", null);
        verifyNoInteractions(lotes);
    }

    @Test
    void consultaLotesVigentesConLaFechaActualDeLimaYTodosLosIdsEnUnaSolaLlamada() {
        MedicamentoDisponibilidadResponse med1 = disponibilidad(10, "MED-010", "Med A", 10, false);
        MedicamentoDisponibilidadResponse med2 = disponibilidad(20, "MED-020", "Med B", 8, true);
        when(consulta.ejecutar("Med", null)).thenReturn(List.of(med1, med2));
        when(lotes.obtenerStockVigente(eq(List.of(10, 20)), any(LocalDate.class)))
                .thenReturn(Map.of(10, 5L, 20, 0L));

        LocalDate antes = LocalDate.now(ZONA_LIMA);
        List<MedicamentoDisponibilidadResponse> resultado = useCase.ejecutar("Med");
        LocalDate despues = LocalDate.now(ZONA_LIMA);

        ArgumentCaptor<LocalDate> fechaCaptor = ArgumentCaptor.forClass(LocalDate.class);
        verify(lotes).obtenerStockVigente(eq(List.of(10, 20)), fechaCaptor.capture());
        assertFalse(fechaCaptor.getValue().isBefore(antes));
        assertFalse(fechaCaptor.getValue().isAfter(despues));

        assertEquals(2, resultado.size());
        assertEquals(5, resultado.get(0).stockActual());
        assertEquals("DISPONIBLE", resultado.get(0).estadoDisponibilidad());
        assertEquals(0, resultado.get(1).stockActual());
        assertEquals("AGOTADO", resultado.get(1).estadoDisponibilidad());
    }

    @Test
    void propagaDatosMedicamentoInvalidosExceptionCuandoLaConsultaDeCatalogoRechazaElTermino() {
        when(consulta.ejecutar("   ", null))
                .thenThrow(new DatosMedicamentoInvalidosException("Debe ingresar un nombre o código de medicamento para buscar."));

        DatosMedicamentoInvalidosException ex = assertThrows(
                DatosMedicamentoInvalidosException.class,
                () -> useCase.ejecutar("   ")
        );

        assertTrue(ex.getMessage().contains("buscar"));
        verifyNoInteractions(lotes);
    }

    @Test
    void propagaDatosInventarioInconsistentesExceptionCuandoElCatalogoDetectaInconsistencia() {
        when(consulta.ejecutar("Paracetamol", null))
                .thenThrow(new DatosInventarioInconsistentesException("Stock negativo inconsistente."));

        assertThrows(DatosInventarioInconsistentesException.class, () -> useCase.ejecutar("Paracetamol"));

        verifyNoInteractions(lotes);
    }

    @Test
    void usaLaFechaExactaDelClockFijoEnZonaAmericaLimaAlConsultarLotesVigentes() {
        // 2026-12-05T02:30:00Z corresponde a 2026-12-04T21:30:00 en America/Lima (UTC-5)
        Clock relojFijo = Clock.fixed(Instant.parse("2026-12-05T02:30:00Z"), ZONA_LIMA);
        ConsultarDisponibilidadVentaUseCase useCaseDeterministico =
                new ConsultarDisponibilidadVentaUseCase(consulta, lotes, relojFijo);
        MedicamentoDisponibilidadResponse med = disponibilidad(10, "MED-010", "Paracetamol", 10, false);
        when(consulta.ejecutar("Paracetamol", null)).thenReturn(List.of(med));
        when(lotes.obtenerStockVigente(List.of(10), LocalDate.of(2026, 12, 4)))
                .thenReturn(Map.of(10, 7L));

        List<MedicamentoDisponibilidadResponse> resultado = useCaseDeterministico.ejecutar("Paracetamol");

        assertEquals(1, resultado.size());
        assertEquals(7, resultado.get(0).stockActual());
        verify(lotes).obtenerStockVigente(List.of(10), LocalDate.of(2026, 12, 4));
    }
}
