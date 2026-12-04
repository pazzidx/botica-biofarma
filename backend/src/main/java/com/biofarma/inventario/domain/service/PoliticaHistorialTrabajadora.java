package com.biofarma.inventario.domain.service;

import com.biofarma.inventario.domain.model.AuthenticatedUser;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.VentaRepository;
import java.util.List;

/**
 * Estrategia concreta de historial de ventas para usuarios sin rol de administración
 * (rol TRABAJADORA): restringe estrictamente la consulta a las ventas propias,
 * ignorando cualquier filtro de otro usuario enviado por el cliente.
 */
public class PoliticaHistorialTrabajadora implements PoliticaConsultaHistorialVentas {

    @Override
    public boolean aplicaPara(AuthenticatedUser usuario) {
        return usuario != null && !usuario.esAdministradora();
    }

    @Override
    public List<Venta> consultar(
            AuthenticatedUser usuario,
            Integer idUsuarioFiltro,
            VentaRepository ventaRepository
    ) {
        return ventaRepository.listarPorUsuarioOrdenadasPorFechaDesc(usuario.idUsuario());
    }
}
