package com.biofarma.inventario.domain.service;

import com.biofarma.inventario.domain.model.AuthenticatedUser;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.VentaRepository;
import java.util.List;

/**
 * Estrategia concreta de historial de ventas para el rol ADMINISTRADORA:
 * consulta el historial completo o filtrado por un usuario responsable específico.
 */
public class PoliticaHistorialAdministradora implements PoliticaConsultaHistorialVentas {

    @Override
    public boolean aplicaPara(AuthenticatedUser usuario) {
        return usuario != null && usuario.esAdministradora();
    }

    @Override
    public List<Venta> consultar(
            AuthenticatedUser usuario,
            Integer idUsuarioFiltro,
            VentaRepository ventaRepository
    ) {
        return idUsuarioFiltro != null
                ? ventaRepository.listarPorUsuarioOrdenadasPorFechaDesc(idUsuarioFiltro)
                : ventaRepository.listarTodasOrdenadasPorFechaDesc();
    }
}
