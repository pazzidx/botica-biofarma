package com.biofarma.inventario.infrastructure.persistence.mapper;

import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.infrastructure.persistence.entity.LoteEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper entre la entidad JPA LoteEntity y la entidad de dominio Lote.
 */
@Component
public class LoteEntityMapper {

    public Lote toDomain(LoteEntity entity) {
        return Lote.reconstruir(
                entity.getIdLote(),
                entity.getIdProducto(),
                entity.getNumeroLote(),
                entity.getRegistroSanitario(),
                entity.getFechaVencimiento(),
                entity.getCantidadInicial(),
                entity.getCantidadActual(),
                entity.getPrecioCompra(),
                entity.getPrecioVenta(),
                entity.getFechaIngreso()
        );
    }

    public LoteEntity toEntity(Lote lote) {
        LoteEntity entity = new LoteEntity();
        entity.setIdLote(lote.getIdLote());
        entity.setIdProducto(lote.getIdProducto());
        entity.setNumeroLote(lote.getNumeroLote());
        entity.setRegistroSanitario(lote.getRegistroSanitario());
        entity.setFechaVencimiento(lote.getFechaVencimiento());
        entity.setCantidadInicial(lote.getCantidadInicial());
        entity.setCantidadActual(lote.getCantidadActual());
        entity.setPrecioCompra(lote.getPrecioCompra());
        entity.setPrecioVenta(lote.getPrecioVenta());
        entity.setFechaIngreso(lote.getFechaIngreso());
        return entity;
    }
}
