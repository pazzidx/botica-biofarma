package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.TicketVentaResponse;
import com.biofarma.inventario.application.mapper.VentaMapper;
import com.biofarma.inventario.domain.exception.VentaNoEncontradaException;
import com.biofarma.inventario.domain.model.AuthenticatedUser;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.VentaRepository;
import com.biofarma.inventario.domain.service.AuthenticatedUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consulta el ticket de una venta existente sin modificar la venta ni el inventario.
 */
@Service
public class ObtenerTicketVentaUseCase {

    private final VentaRepository ventaRepository;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final VentaMapper ventaMapper;

    public ObtenerTicketVentaUseCase(
            VentaRepository ventaRepository,
            AuthenticatedUserProvider authenticatedUserProvider,
            VentaMapper ventaMapper
    ) {
        this.ventaRepository = ventaRepository;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.ventaMapper = ventaMapper;
    }

    @Transactional(readOnly = true)
    public TicketVentaResponse ejecutar(Integer idVenta) {
        AuthenticatedUser usuarioActual = authenticatedUserProvider.obtenerUsuarioAutenticado();
        Venta venta = ventaRepository.buscarPorIdConDetalle(idVenta)
                .orElseThrow(() -> new VentaNoEncontradaException(idVenta));

        venta.validarAcceso(usuarioActual);
        return ventaMapper.toTicketResponse(venta);
    }
}
