package com.biofarma.inventario.infrastructure.persistence.repository;

import com.biofarma.inventario.infrastructure.persistence.entity.LoteEntity;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio Spring Data JPA para la tabla Lotes.
 */
public interface SpringDataLoteRepository extends JpaRepository<LoteEntity, Integer> {

    @Query("""
            SELECT l.idProducto AS idProducto, SUM(l.cantidadActual) AS stock
            FROM LoteEntity l
            WHERE l.idProducto IN :ids
              AND l.cantidadActual > 0
              AND l.fechaVencimiento > :fechaReferencia
            GROUP BY l.idProducto
            """)
    List<StockVigente> obtenerStockVigente(@Param("ids") List<Integer> ids,
                                          @Param("fechaReferencia") LocalDate fechaReferencia);

    interface StockVigente {
        Integer getIdProducto();
        Long getStock();
    }

    Optional<LoteEntity> findByNumeroLoteIgnoreCase(String numeroLote);

    List<LoteEntity> findByCantidadActualGreaterThanAndFechaVencimientoLessThanEqualOrderByFechaVencimientoAsc(
            int cantidadMinima,
            LocalDate fechaCorte
    );

    List<LoteEntity> findByCantidadActualGreaterThanOrderByFechaVencimientoAscIdLoteAsc(int cantidadMinima);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT l
            FROM LoteEntity l
            WHERE l.idProducto = :idProducto
              AND l.cantidadActual > 0
              AND l.fechaVencimiento > :fechaReferencia
            ORDER BY l.fechaVencimiento ASC, l.idLote ASC
            """)
    List<LoteEntity> findVigentesFefoParaActualizar(
            @Param("idProducto") Integer idProducto,
            @Param("fechaReferencia") LocalDate fechaReferencia
    );
}
