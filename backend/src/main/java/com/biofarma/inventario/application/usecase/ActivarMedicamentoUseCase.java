package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.MedicamentoResponse;
import com.biofarma.inventario.application.mapper.MedicamentoMapper;
import com.biofarma.inventario.domain.exception.MedicamentoNoEncontradoException;
import com.biofarma.inventario.domain.model.Medicamento;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso para reactivar lógicamente un medicamento del catálogo (HU-04).
 */
@Service
public class ActivarMedicamentoUseCase {

    private final MedicamentoRepository medicamentoRepository;
    private final MedicamentoMapper medicamentoMapper;

    public ActivarMedicamentoUseCase(
            MedicamentoRepository medicamentoRepository,
            MedicamentoMapper medicamentoMapper
    ) {
        this.medicamentoRepository = medicamentoRepository;
        this.medicamentoMapper = medicamentoMapper;
    }

    @Transactional
    public MedicamentoResponse ejecutar(Integer idProducto) {
        Medicamento existente = medicamentoRepository.findById(idProducto)
                .orElseThrow(() -> new MedicamentoNoEncontradoException(idProducto));

        Medicamento activado = existente.activar();
        Medicamento guardado = medicamentoRepository.save(activado);
        return medicamentoMapper.toResponse(guardado);
    }
}
