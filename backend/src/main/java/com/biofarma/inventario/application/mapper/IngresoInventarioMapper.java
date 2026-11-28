package com.biofarma.inventario.application.mapper;

import com.biofarma.inventario.application.dto.IngresoInventarioResponse;
import com.biofarma.inventario.domain.model.IngresoInventario;
import com.biofarma.inventario.domain.model.IngresoInventarioResumen;
import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.model.Medicamento;
import org.springframework.stereotype.Component;

/**
 * Mapper entre los modelos de dominio de HU-06 y su DTO de respuesta.
 */
@Component
public class IngresoInventarioMapper {

    public IngresoInventarioResponse toResponse(
            IngresoInventario ingreso,
            Lote lote,
            Medicamento medicamento,
            String usuarioRegistro,
            int stockActualResultante
    ) {
        return new IngresoInventarioResponse(
                ingreso.getIdIngreso(),
                medicamento.getIdProducto(),
                medicamento.getCodigoProducto(),
                medicamento.getNombreComercial(),
                lote.getNumeroLote(),
                lote.getFechaVencimiento(),
                ingreso.getCantidadRecibida(),
                ingreso.getCantidadFaltante(),
                ingreso.getObservacionFaltantes(),
                usuarioRegistro,
                ingreso.getFechaIngreso(),
                stockActualResultante
        );
    }

    public IngresoInventarioResponse toResponse(IngresoInventarioResumen resumen) {
        return new IngresoInventarioResponse(
                resumen.idIngreso(),
                resumen.idProducto(),
                resumen.codigoProducto(),
                resumen.nombreMedicamento(),
                resumen.numeroLote(),
                resumen.fechaVencimiento(),
                resumen.cantidadRecibida(),
                resumen.cantidadFaltante(),
                resumen.observacionFaltantes(),
                resumen.usuarioRegistro(),
                resumen.fechaIngreso(),
                null
        );
    }
}
