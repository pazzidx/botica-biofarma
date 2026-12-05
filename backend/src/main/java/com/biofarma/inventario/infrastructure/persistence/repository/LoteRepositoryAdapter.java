package com.biofarma.inventario.infrastructure.persistence.repository;

import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.repository.LoteRepository;
import com.biofarma.inventario.infrastructure.persistence.entity.LoteEntity;
import com.biofarma.inventario.infrastructure.persistence.mapper.LoteEntityMapper;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * Adaptador JPA que implementa el puerto LoteRepository del dominio (HU-06, HU-07).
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

    @Override
    public List<Lote> listarConStockVencimientoHasta(LocalDate fechaCorte) {
        if (fechaCorte == null) {
            return List.of();
        }
        return springDataLoteRepository
                .findByCantidadActualGreaterThanAndFechaVencimientoLessThanEqualOrderByFechaVencimientoAsc(
                        0,
                        fechaCorte
                )
                .stream()
                .map(loteEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<Lote> listarConStockOrdenadosFefo() {
        return springDataLoteRepository
                .findByCantidadActualGreaterThanOrderByFechaVencimientoAscIdLoteAsc(0)
                .stream()
                .map(loteEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Map<Integer, Long> obtenerStockVigente(List<Integer> idsProductos, LocalDate fechaReferencia) {
        Map<Integer, Long> saldos = new HashMap<>();
        springDataLoteRepository.obtenerStockVigente(idsProductos, fechaReferencia)
                .forEach(fila -> saldos.put(fila.getIdProducto(), fila.getStock()));
        return saldos;
    }

    @Override
    public List<Lote> listarVigentesFefo(Integer idProducto, LocalDate fechaReferencia) {
        if (idProducto == null || fechaReferencia == null) {
            return List.of();
        }
        return springDataLoteRepository
                .findVigentesFefoParaActualizar(idProducto, fechaReferencia)
                .stream()
                .map(loteEntityMapper::toDomain)
                .toList();
    }
}
