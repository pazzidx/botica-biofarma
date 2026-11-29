package com.biofarma.inventario.application.mapper;

import com.biofarma.inventario.application.dto.DetalleVentaResponse;
import com.biofarma.inventario.application.dto.TicketItemResponse;
import com.biofarma.inventario.application.dto.TicketVentaResponse;
import com.biofarma.inventario.application.dto.VentaDetalleResponse;
import com.biofarma.inventario.application.dto.VentaResumenResponse;
import com.biofarma.inventario.domain.model.DetalleVenta;
import com.biofarma.inventario.domain.model.Venta;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Conversor entre entidades de dominio de ventas y DTOs de salida.
 */
@Component
public class VentaMapper {

    public VentaResumenResponse toResumenResponse(Venta venta) {
        return new VentaResumenResponse(
                venta.getIdVenta(),
                venta.getNumeroTicket(),
                venta.getIdUsuario(),
                venta.getCodigoUsuario(),
                venta.getNombreUsuario(),
                venta.getFechaVenta(),
                venta.getTotal(),
                venta.getEstado(),
                venta.getCantidadItems()
        );
    }

    public VentaDetalleResponse toDetalleResponse(Venta venta) {
        List<DetalleVentaResponse> detalles = venta.getDetalles().stream()
                .map(this::toDetalleItemResponse)
                .toList();

        var constancia = venta.getConstanciaReceta();
        return new VentaDetalleResponse(
                venta.getIdVenta(),
                venta.getNumeroTicket(),
                venta.getIdUsuario(),
                venta.getCodigoUsuario(),
                venta.getNombreUsuario(),
                venta.getFechaVenta(),
                venta.getTotal(),
                venta.getEstado(),
                detalles,
                constancia == null ? null : constancia.codigo(),
                constancia == null ? null : constancia.observacion()
        );
    }

    public TicketVentaResponse toTicketResponse(Venta venta) {
        List<TicketItemResponse> items = venta.getDetalles().stream()
                .map(this::toTicketItemResponse)
                .toList();

        return new TicketVentaResponse(
                venta.getIdVenta(),
                "Botica Biofarma",
                "TICKET INTERNO DE VENTA",
                venta.obtenerNumeroOperacion(),
                venta.getNumeroTicket(),
                venta.getFechaVenta(),
                venta.obtenerResponsableVisible(),
                venta.getCodigoUsuario(),
                venta.getEstado(),
                "PEN",
                "S/",
                venta.getCantidadItems(),
                venta.getTotal(),
                items
        );
    }

    private DetalleVentaResponse toDetalleItemResponse(DetalleVenta detalle) {
        return new DetalleVentaResponse(
                detalle.getIdDetalle(),
                detalle.getIdLote(),
                detalle.getNombreProducto(),
                detalle.getNumeroLote(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getSubtotal()
        );
    }

    private TicketItemResponse toTicketItemResponse(DetalleVenta detalle) {
        return new TicketItemResponse(
                detalle.getIdDetalle(),
                detalle.getNombreProducto(),
                detalle.getNumeroLote(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getSubtotal()
        );
    }
}
