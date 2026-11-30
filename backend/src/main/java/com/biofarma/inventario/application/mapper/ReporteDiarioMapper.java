package com.biofarma.inventario.application.mapper;

import com.biofarma.inventario.application.dto.InventarioCierreDTO;
import com.biofarma.inventario.application.dto.ReporteDiarioResponse;
import com.biofarma.inventario.application.dto.ResumenTrabajadoraReporteDTO;
import com.biofarma.inventario.domain.model.InventarioCierreItem;
import com.biofarma.inventario.domain.model.ReporteDiario;
import com.biofarma.inventario.domain.model.ResumenTrabajadoraReporte;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Mapper entre modelos de dominio del reporte diario y sus DTOs de respuesta (HU-12).
 */
@Component
public class ReporteDiarioMapper {

    public ReporteDiarioResponse toResponse(ReporteDiario reporte) {
        List<ResumenTrabajadoraReporteDTO> desglose = reporte.desgloseTrabajadoras().stream()
                .map(this::toResumenTrabajadoraDto)
                .toList();

        List<InventarioCierreDTO> inventario = reporte.inventarioCierre().stream()
                .map(this::toInventarioCierreDto)
                .toList();

        return new ReporteDiarioResponse(
                reporte.fechaConsultada(),
                reporte.totalVendidoSoles(),
                reporte.totalUnidadesVendidas(),
                reporte.cantidadVentas(),
                reporte.totalAlertasStock(),
                desglose,
                inventario
        );
    }

    private ResumenTrabajadoraReporteDTO toResumenTrabajadoraDto(ResumenTrabajadoraReporte item) {
        return new ResumenTrabajadoraReporteDTO(
                item.idUsuario(),
                item.codigoUsuario(),
                item.nombreCompleto(),
                item.cantidadVentas(),
                item.montoRecaudadoSoles()
        );
    }

    private InventarioCierreDTO toInventarioCierreDto(InventarioCierreItem item) {
        return new InventarioCierreDTO(
                item.idProducto(),
                item.codigo(),
                item.nombre(),
                item.presentacion(),
                item.precioUnitario(),
                item.stockActual(),
                item.stockMinimo(),
                item.estado().etiqueta()
        );
    }
}
