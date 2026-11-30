package com.biofarma.inventario.domain.repository;

import com.biofarma.inventario.domain.model.Venta;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para persistir y consultar ventas y su detalle.
 */
public interface VentaRepository {

    List<Venta> listarTodasOrdenadasPorFechaDesc();

    List<Venta> listarPorUsuarioOrdenadasPorFechaDesc(Integer idUsuario);

    List<Venta> listarPorRangoFecha(LocalDateTime inicioInclusivo, LocalDateTime finExclusivo);

    Optional<Venta> buscarPorIdConDetalle(Integer idVenta);

    /**
     * Persiste una nueva venta con sus detalles y retorna el registro guardado con su
     * identificador generado (HU-08 / ST-08.1).
     *
     * @param venta entidad de dominio con cabecera y detalles a persistir
     * @return venta guardada en base de datos con idVenta asignado
     */
    Venta guardar(Venta venta);
}
