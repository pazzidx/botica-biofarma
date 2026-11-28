package com.biofarma.inventario.infrastructure.persistence.repository;

import com.biofarma.inventario.infrastructure.persistence.entity.LoteEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio Spring Data JPA para la tabla Lotes.
 */
public interface SpringDataLoteRepository extends JpaRepository<LoteEntity, Integer> {

    Optional<LoteEntity> findByNumeroLoteIgnoreCase(String numeroLote);
}
