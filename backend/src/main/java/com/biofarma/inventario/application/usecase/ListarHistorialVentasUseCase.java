package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.VentaResumenResponse;
import com.biofarma.inventario.application.mapper.VentaMapper;
import com.biofarma.inventario.domain.exception.AccesoVentaDenegadoException;
import com.biofarma.inventario.domain.model.AuthenticatedUser;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.VentaRepository;
import com.biofarma.inventario.domain.service.AuthenticatedUserProvider;
import com.biofarma.inventario.domain.service.PoliticaConsultaHistorialVentas;
import com.biofarma.inventario.domain.service.PoliticaHistorialAdministradora;
import com.biofarma.inventario.domain.service.PoliticaHistorialTrabajadora;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso HU-03 (ST-03.1): Lista el historial de ventas delegando la regla de visibilidad
 * por rol a estrategias de {@link PoliticaConsultaHistorialVentas} (Patrón GoF Strategy).
 */
@Service
public class ListarHistorialVentasUseCase {

    private final VentaRepository ventaRepository;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final VentaMapper ventaMapper;
    private final List<PoliticaConsultaHistorialVentas> politicasConsulta;

    @Autowired
    public ListarHistorialVentasUseCase(
            VentaRepository ventaRepository,
            AuthenticatedUserProvider authenticatedUserProvider,
            VentaMapper ventaMapper
    ) {
        this(
                ventaRepository,
                authenticatedUserProvider,
                ventaMapper,
                List.of(
                        new PoliticaHistorialAdministradora(),
                        new PoliticaHistorialTrabajadora()
                )
        );
    }

    public ListarHistorialVentasUseCase(
            VentaRepository ventaRepository,
            AuthenticatedUserProvider authenticatedUserProvider,
            VentaMapper ventaMapper,
            List<PoliticaConsultaHistorialVentas> politicasConsulta
    ) {
        this.ventaRepository = ventaRepository;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.ventaMapper = ventaMapper;
        this.politicasConsulta = List.copyOf(politicasConsulta);
    }

    @Transactional(readOnly = true)
    public List<VentaResumenResponse> ejecutar() {
        return ejecutar(null);
    }

    /**
     * Lista el historial de ventas aplicando la estrategia de visibilidad correspondiente
     * al usuario autenticado (HU-03 / HU-11).
     */
    @Transactional(readOnly = true)
    public List<VentaResumenResponse> ejecutar(Integer idUsuarioFiltro) {
        AuthenticatedUser usuarioActual = authenticatedUserProvider.obtenerUsuarioAutenticado();
        PoliticaConsultaHistorialVentas politica = seleccionarPolitica(usuarioActual);

        List<Venta> ventas = politica.consultar(usuarioActual, idUsuarioFiltro, ventaRepository);

        return ventas.stream()
                .map(ventaMapper::toResumenResponse)
                .toList();
    }

    private PoliticaConsultaHistorialVentas seleccionarPolitica(AuthenticatedUser usuarioActual) {
        return politicasConsulta.stream()
                .filter(politica -> politica.aplicaPara(usuarioActual))
                .findFirst()
                .orElseThrow(() -> new AccesoVentaDenegadoException(
                        "No existe una política de consulta de historial para el usuario autenticado."
                ));
    }
}
