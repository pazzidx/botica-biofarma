package com.biofarma.inventario.infrastructure.persistence.repository;

import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.repository.LoteRepository;
import com.biofarma.inventario.infrastructure.persistence.entity.LoteEntity;
import com.biofarma.inventario.infrastructure.persistence.mapper.LoteEntityMapper;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * Adaptador JPA que implementa el puerto LoteRepository del dominio (HU-06).
 */
@Repository
public class LoteRepositoryAdapter implements LoteRepository {

    private final SpringDataLoteRepository springDataLoteRepository;
    private final LoteEntityMapper loteEntityMapper;

    public LoteRepositoryAdapter(
            SpringDataLoteRepository springDataLoteRepository,
            LoteEntityMapper loteEntityMapper
    ) {
        this.springDataLoteRepository = springDataLoteRepository;
        this.loteEntityMapper = loteEntityMapper;
    }

    @Override
    public Optional<Lote> buscarPorNumeroLote(String numeroLote) {
        if (numeroLote == null || numeroLote.isBlank()) {
            return Optional.empty();
        }
        return springDataLoteRepository.findByNumeroLoteIgnoreCase(numeroLote.trim())
                .map(loteEntityMapper::toDomain);
    }

    @Override
    public Lote save(Lote lote) {
        LoteEntity entity = loteEntityMapper.toEntity(lote);
        return loteEntityMapper.toDomain(springDataLoteRepository.save(entity));
    }
}
