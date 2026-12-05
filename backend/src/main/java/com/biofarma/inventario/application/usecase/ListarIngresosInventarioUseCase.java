package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.IngresoInventarioResponse;
import com.biofarma.inventario.application.dto.ResumenIngresosHoyResponse;
import com.biofarma.inventario.application.mapper.IngresoInventarioMapper;
import com.biofarma.inventario.domain.model.IngresoInventarioResumen;
import com.biofarma.inventario.domain.repository.IngresoInventarioRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso para consultar el historial de ingresos de mercadería ordenado del
 * más reciente al más antiguo y calcular los KPIs reales del día actual (HU-06).
 */
@Service
public class ListarIngresosInventarioUseCase {

    private final IngresoInventarioRepository ingresoInventarioRepository;
    private final IngresoInventarioMapper mapper;
    private final Clock clock;

    @Autowired
    public ListarIngresosInventarioUseCase(
            IngresoInventarioRepository ingresoInventarioRepository,
            IngresoInventarioMapper mapper
    ) {
        this(ingresoInventarioRepository, mapper, Clock.systemDefaultZone());
    }

    public ListarIngresosInventarioUseCase(
            IngresoInventarioRepository ingresoInventarioRepository,
            IngresoInventarioMapper mapper,
            Clock clock
    ) {
        this.ingresoInventarioRepository = ingresoInventarioRepository;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<IngresoInventarioResponse> ejecutar() {
        return ingresoInventarioRepository.listarRecientes()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumenIngresosHoyResponse obtenerResumenHoy() {
        LocalDate hoy = LocalDate.now(clock);
        List<IngresoInventarioResumen> delDia = ingresoInventarioRepository.listarRecientes()
                .stream()
                .filter(ingreso -> ingreso.fechaIngreso() != null
                        && hoy.equals(ingreso.fechaIngreso().toLocalDate()))
                .toList();

        long unidadesBuenEstado = delDia.stream()
                .mapToLong(IngresoInventarioResumen::cantidadRecibida)
                .sum();
        long unidadesFaltantes = delDia.stream()
                .mapToLong(ingreso -> ingreso.cantidadFaltante() != null ? ingreso.cantidadFaltante() : 0L)
                .sum();

        return new ResumenIngresosHoyResponse(hoy, delDia.size(), unidadesBuenEstado, unidadesFaltantes);
    }
}
