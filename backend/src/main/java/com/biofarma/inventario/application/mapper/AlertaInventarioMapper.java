package com.biofarma.inventario.application.mapper;

import com.biofarma.inventario.application.dto.AlertaStockResponse;
import com.biofarma.inventario.application.dto.AlertaVencimientoResponse;
import com.biofarma.inventario.domain.model.AlertaStockMinimo;
import com.biofarma.inventario.domain.model.AlertaVencimientoLote;
import org.springframework.stereotype.Component;

/**
 * Mapper entre los modelos de dominio de alertas preventivas y los DTOs REST (HU-07).
 */
@Component
public class AlertaInventarioMapper {

    public AlertaStockResponse toStockResponse(AlertaStockMinimo alerta) {
        return new AlertaStockResponse(
                alerta.idProducto(),
                alerta.codigoProducto(),
                alerta.nombreComercial(),
                alerta.presentacion(),
                alerta.stockActual(),
                alerta.stockMinimo(),
                alerta.agotado(),
                alerta.motivo()
        );
    }

    public AlertaVencimientoResponse toVencimientoResponse(AlertaVencimientoLote alerta) {
        return new AlertaVencimientoResponse(
                alerta.idLote(),
                alerta.idProducto(),
                alerta.codigoProducto(),
                alerta.nombreComercial(),
                alerta.presentacion(),
                alerta.numeroLote(),
                alerta.fechaVencimiento(),
                alerta.cantidadActual(),
                alerta.diasRestantes(),
                alerta.nivelAlerta().name(),
                alerta.nivelAlerta().etiqueta(),
                alerta.nivelAlerta().prioridad(),
                alerta.motivo()
        );
    }
}
