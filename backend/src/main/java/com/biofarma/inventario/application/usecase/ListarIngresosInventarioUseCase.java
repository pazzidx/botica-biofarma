package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.IngresoInventarioResponse;
import com.biofarma.inventario.application.mapper.IngresoInventarioMapper;
import com.biofarma.inventario.domain.repository.IngresoInventarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso para consultar el historial de ingresos de mercadería ordenado del
 * más reciente al más antiguo (HU-06 / CA-04).
 */
@Service
public class ListarIngresosInventarioUseCase {

    private final IngresoInventarioRepository ingresoInventarioRepository;
    private final IngresoInventarioMapper mapper;

    public ListarIngresosInventarioUseCase(
            IngresoInventarioRepository ingresoInventarioRepository,
            IngresoInventarioMapper mapper
    ) {
        this.ingresoInventarioRepository = ingresoInventarioRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<IngresoInventarioResponse> ejecutar() {
        return ingresoInventarioRepository.listarRecientes()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }
}
