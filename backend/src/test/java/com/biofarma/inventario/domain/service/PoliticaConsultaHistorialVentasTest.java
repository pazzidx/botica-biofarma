package com.biofarma.inventario.domain.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.biofarma.inventario.domain.model.AuthenticatedUser;
import com.biofarma.inventario.domain.model.RolNombre;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.VentaRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias de las estrategias concretas de {@link PoliticaConsultaHistorialVentas}
 * (Patrón GoF Strategy - Fase 5).
 */
class PoliticaConsultaHistorialVentasTest {

    private final AuthenticatedUser admin = new AuthenticatedUser(1, "admin", RolNombre.ADMINISTRADORA);
    private final AuthenticatedUser trabajadora = new AuthenticatedUser(2, "trab01", RolNombre.TRABAJADORA);

    private static Venta venta(int id, int idUsuario) {
        return new Venta(
                id, "V-00" + id, idUsuario, "user" + idUsuario, "Usuario " + idUsuario,
                LocalDateTime.of(2026, 12, 4, 10, 0), new BigDecimal("25.00"), "COMPLETADA", List.of()
        );
    }

    @Test
    void politicaAdministradoraAplicaSoloAAdministradoraYPermiteConsultarTodoOFiltrar() {
        PoliticaConsultaHistorialVentas politica = new PoliticaHistorialAdministradora();
        VentaRepository repo = mock(VentaRepository.class);
        List<Venta> todas = List.of(venta(1, 2), venta(2, 3));
        List<Venta> filtradas = List.of(venta(2, 3));
        when(repo.listarTodasOrdenadasPorFechaDesc()).thenReturn(todas);
        when(repo.listarPorUsuarioOrdenadasPorFechaDesc(3)).thenReturn(filtradas);

        assertTrue(politica.aplicaPara(admin));
        assertFalse(politica.aplicaPara(trabajadora));
        assertFalse(politica.aplicaPara(null));

        assertEquals(todas, politica.consultar(admin, null, repo));
        assertEquals(filtradas, politica.consultar(admin, 3, repo));
        verify(repo).listarTodasOrdenadasPorFechaDesc();
        verify(repo).listarPorUsuarioOrdenadasPorFechaDesc(3);
    }

    @Test
    void politicaTrabajadoraAplicaANoAdministradoraEIgnoraFiltroExterno() {
        PoliticaConsultaHistorialVentas politica = new PoliticaHistorialTrabajadora();
        VentaRepository repo = mock(VentaRepository.class);
        List<Venta> propias = List.of(venta(1, 2));
        when(repo.listarPorUsuarioOrdenadasPorFechaDesc(2)).thenReturn(propias);

        assertTrue(politica.aplicaPara(trabajadora));
        assertFalse(politica.aplicaPara(admin));
        assertFalse(politica.aplicaPara(null));

        assertEquals(propias, politica.consultar(trabajadora, 99, repo));
        verify(repo).listarPorUsuarioOrdenadasPorFechaDesc(2);
        verify(repo, never()).listarPorUsuarioOrdenadasPorFechaDesc(99);
        verify(repo, never()).listarTodasOrdenadasPorFechaDesc();
    }
}
