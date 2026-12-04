package com.biofarma.inventario.domain.service;

import com.biofarma.inventario.domain.model.AuthenticatedUser;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.VentaRepository;
import java.util.List;

/**
 * Estrategia de dominio que define el alcance de consulta del historial de ventas
 * según el rol del usuario autenticado (Patrón GoF Strategy - HU-03 / HU-11).
 */
public interface PoliticaConsultaHistorialVentas {

    /**
     * Indica si esta estrategia corresponde al perfil del usuario autenticado.
     */
    boolean aplicaPara(AuthenticatedUser usuario);

    /**
     * Ejecuta la consulta de ventas aplicando las reglas de visibilidad del rol.
     */
    List<Venta> consultar(
            AuthenticatedUser usuario,
            Integer idUsuarioFiltro,
            VentaRepository ventaRepository
    );
}
