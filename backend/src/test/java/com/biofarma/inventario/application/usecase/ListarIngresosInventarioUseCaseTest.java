package com.biofarma.inventario.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.biofarma.inventario.application.dto.IngresoInventarioResponse;
import com.biofarma.inventario.application.mapper.IngresoInventarioMapper;
import com.biofarma.inventario.domain.model.IngresoInventarioResumen;
import com.biofarma.inventario.domain.repository.IngresoInventarioRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ListarIngresosInventarioUseCaseTest {

    @Mock
    private IngresoInventarioRepository ingresoInventarioRepository;

    private ListarIngresosInventarioUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ListarIngresosInventarioUseCase(
                ingresoInventarioRepository,
                new IngresoInventarioMapper()
        );
    }

    @Test
    void ca04_deberiaListarElHistorialDelMasRecienteAlMasAntiguoConTrazabilidadCompleta() {
        IngresoInventarioResumen reciente = new IngresoInventarioResumen(
                2, 1, "MED-001", "Paracetamol 500mg", "LOT-2027-B",
                LocalDate.of(2027, 10, 31), 30, 2, "Faltaron 2 unidades",
                "admin", LocalDateTime.of(2026, 11, 28, 10, 30)
        );
        IngresoInventarioResumen anterior = new IngresoInventarioResumen(
                1, 1, "MED-001", "Paracetamol 500mg", "LOT-2027-A",
                LocalDate.of(2027, 8, 31), 100, null, null,
                "admin", LocalDateTime.of(2026, 11, 27, 9, 0)
        );
        when(ingresoInventarioRepository.listarRecientes()).thenReturn(List.of(reciente, anterior));

        List<IngresoInventarioResponse> respuesta = useCase.ejecutar();

        assertEquals(2, respuesta.size());
        assertEquals(2, respuesta.get(0).idIngreso());
        assertEquals("LOT-2027-B", respuesta.get(0).numeroLote());
        assertEquals(2, respuesta.get(0).cantidadFaltante());
        assertEquals("Faltaron 2 unidades", respuesta.get(0).observacion());
        assertEquals("admin", respuesta.get(0).usuarioRegistro());
        assertEquals(LocalDateTime.of(2026, 11, 28, 10, 30), respuesta.get(0).fechaRegistro());
        assertEquals(1, respuesta.get(1).idIngreso());
        assertTrue(respuesta.get(1).fechaRegistro().isBefore(respuesta.get(0).fechaRegistro()));
    }
}
