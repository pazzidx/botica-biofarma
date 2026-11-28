package com.biofarma.inventario.infrastructure.persistence.mapper;

import com.biofarma.inventario.domain.model.IngresoInventario;
import com.biofarma.inventario.domain.model.IngresoInventarioResumen;
import com.biofarma.inventario.infrastructure.persistence.entity.IngresoInventarioEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.LoteEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.ProductoEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.UsuarioEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper entre IngresoInventarioEntity y los modelos de dominio de HU-06.
 */
@Component
public class IngresoInventarioEntityMapper {

    public IngresoInventario toDomain(IngresoInventarioEntity entity) {
        return IngresoInventario.reconstruir(
                entity.getIdIngreso(),
                entity.getProducto().getIdProducto(),
                entity.getLote().getIdLote(),
                entity.getUsuario().getIdUsuario(),
                entity.getCantidadRecibida(),
                entity.getCantidadFaltante(),
                entity.getObservacionFaltantes(),
                entity.getFechaIngreso()
        );
    }

    public IngresoInventarioEntity toEntity(
            IngresoInventario ingreso,
            ProductoEntity producto,
            LoteEntity lote,
            UsuarioEntity usuario
    ) {
        IngresoInventarioEntity entity = new IngresoInventarioEntity();
        entity.setIdIngreso(ingreso.getIdIngreso());
        entity.setProducto(producto);
        entity.setLote(lote);
        entity.setUsuario(usuario);
        entity.setCantidadRecibida(ingreso.getCantidadRecibida());
        entity.setCantidadFaltante(ingreso.getCantidadFaltante());
        entity.setObservacionFaltantes(ingreso.getObservacionFaltantes());
        entity.setFechaIngreso(ingreso.getFechaIngreso());
        return entity;
    }

    public IngresoInventarioResumen toResumen(IngresoInventarioEntity entity) {
        return new IngresoInventarioResumen(
                entity.getIdIngreso(),
                entity.getProducto().getIdProducto(),
                entity.getProducto().getCodigoProducto(),
                entity.getProducto().getNombreComercial(),
                entity.getLote().getNumeroLote(),
                entity.getLote().getFechaVencimiento(),
                entity.getCantidadRecibida(),
                entity.getCantidadFaltante(),
                entity.getObservacionFaltantes(),
                entity.getUsuario().getCodigoUsuario(),
                entity.getFechaIngreso()
        );
    }
}
