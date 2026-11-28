package com.biofarma.inventario.infrastructure.persistence.repository;

import com.biofarma.inventario.infrastructure.persistence.entity.IngresoInventarioEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Repositorio Spring Data JPA para la tabla ingresos_inventario.
 */
public interface SpringDataIngresoInventarioRepository extends JpaRepository<IngresoInventarioEntity, Integer> {

    @Query("""
            SELECT i
            FROM IngresoInventarioEntity i
            JOIN FETCH i.producto
            JOIN FETCH i.lote
            JOIN FETCH i.usuario
            ORDER BY i.fechaIngreso DESC, i.idIngreso DESC
            """)
    List<IngresoInventarioEntity> findAllRecientes();
}
