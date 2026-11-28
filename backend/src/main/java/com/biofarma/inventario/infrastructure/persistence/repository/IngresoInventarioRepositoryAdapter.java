package com.biofarma.inventario.infrastructure.persistence.repository;

import com.biofarma.inventario.domain.model.IngresoInventario;
import com.biofarma.inventario.domain.model.IngresoInventarioResumen;
import com.biofarma.inventario.domain.repository.IngresoInventarioRepository;
import com.biofarma.inventario.infrastructure.persistence.entity.IngresoInventarioEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.LoteEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.ProductoEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.UsuarioEntity;
import com.biofarma.inventario.infrastructure.persistence.mapper.IngresoInventarioEntityMapper;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.stereotype.Repository;

/**
 * Adaptador JPA que implementa el puerto IngresoInventarioRepository del dominio (HU-06).
 */
@Repository
public class IngresoInventarioRepositoryAdapter implements IngresoInventarioRepository {

    private final SpringDataIngresoInventarioRepository springDataIngresoRepository;
    private final IngresoInventarioEntityMapper mapper;
    private final EntityManager entityManager;

    public IngresoInventarioRepositoryAdapter(
            SpringDataIngresoInventarioRepository springDataIngresoRepository,
            IngresoInventarioEntityMapper mapper,
            EntityManager entityManager
    ) {
        this.springDataIngresoRepository = springDataIngresoRepository;
        this.mapper = mapper;
        this.entityManager = entityManager;
    }

    @Override
    public IngresoInventario save(IngresoInventario ingreso) {
        IngresoInventarioEntity entity = mapper.toEntity(
                ingreso,
                entityManager.getReference(ProductoEntity.class, ingreso.getIdProducto()),
                entityManager.getReference(LoteEntity.class, ingreso.getIdLote()),
                entityManager.getReference(UsuarioEntity.class, ingreso.getIdUsuario())
        );
        return mapper.toDomain(springDataIngresoRepository.save(entity));
    }

    @Override
    public List<IngresoInventarioResumen> listarRecientes() {
        return springDataIngresoRepository.findAllRecientes()
                .stream()
                .map(mapper::toResumen)
                .toList();
    }
}
