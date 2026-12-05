package com.biofarma.inventario.domain.model;

import com.biofarma.inventario.domain.exception.DatosIngresoInvalidosException;
import java.time.LocalDateTime;

/**
 * Entidad pura de dominio que representa el movimiento de entrada de mercadería
 * (HU-06). La cantidad faltante y la observación son informativas y nunca
 * incrementan el stock.
 */
public class IngresoInventario {

    private static final int MAX_OBSERVACION_LENGTH = 255;

    private final Integer idIngreso;
    private final Integer idProducto;
    private final Integer idLote;
    private final Integer idUsuario;
    private final int cantidadRecibida;
    private final Integer cantidadFaltante;
    private final String observacionFaltantes;
    private final LocalDateTime fechaIngreso;

    private IngresoInventario(
            Integer idIngreso,
            Integer idProducto,
            Integer idLote,
            Integer idUsuario,
            int cantidadRecibida,
            Integer cantidadFaltante,
            String observacionFaltantes,
            LocalDateTime fechaIngreso
    ) {
        this.idIngreso = idIngreso;
        this.idProducto = idProducto;
        this.idLote = idLote;
        this.idUsuario = idUsuario;
        this.cantidadRecibida = cantidadRecibida;
        this.cantidadFaltante = cantidadFaltante;
        this.observacionFaltantes = observacionFaltantes;
        this.fechaIngreso = fechaIngreso;
    }

    /**
     * Registra un movimiento de entrada validando las reglas de negocio CA-01, CA-02 y CA-04.
     */
    public static IngresoInventario registrar(
            Integer idProducto,
            Integer idLote,
            Integer idUsuario,
            int cantidadRecibida,
            Integer cantidadFaltante,
            String observacionFaltantes
    ) {
        if (idProducto == null || idLote == null || idUsuario == null) {
            throw new DatosIngresoInvalidosException(
                    "El medicamento, el lote y el usuario responsable son obligatorios."
            );
        }
        if (cantidadRecibida <= 0) {
            throw new DatosIngresoInvalidosException(
                    "La cantidad recibida en buen estado debe ser mayor a cero."
            );
        }
        if (cantidadFaltante != null && cantidadFaltante < 0) {
            throw new DatosIngresoInvalidosException(
                    "La cantidad de unidades faltantes no puede ser negativa."
            );
        }
        String observacionNormalizada = normalizarObservacion(observacionFaltantes);
        if (cantidadFaltante != null && cantidadFaltante > 0 && observacionNormalizada == null) {
            throw new DatosIngresoInvalidosException(
                    "Debe ingresar una observación cuando existen unidades faltantes o dañadas."
            );
        }
        return new IngresoInventario(
                null,
                idProducto,
                idLote,
                idUsuario,
                cantidadRecibida,
                cantidadFaltante,
                observacionNormalizada,
                LocalDateTime.now()
        );
    }

    /**
     * Reconstruye un movimiento existente desde la capa de persistencia.
     */
    public static IngresoInventario reconstruir(
            Integer idIngreso,
            Integer idProducto,
            Integer idLote,
            Integer idUsuario,
            int cantidadRecibida,
            Integer cantidadFaltante,
            String observacionFaltantes,
            LocalDateTime fechaIngreso
    ) {
        return new IngresoInventario(
                idIngreso,
                idProducto,
                idLote,
                idUsuario,
                cantidadRecibida,
                cantidadFaltante,
                observacionFaltantes,
                fechaIngreso
        );
    }

    private static String normalizarObservacion(String observacion) {
        if (observacion == null || observacion.isBlank()) {
            return null;
        }
        String normalizada = observacion.trim();
        if (normalizada.length() > MAX_OBSERVACION_LENGTH) {
            throw new DatosIngresoInvalidosException(
                    "La observación no puede superar los " + MAX_OBSERVACION_LENGTH + " caracteres."
            );
        }
        return normalizada;
    }

    public Integer getIdIngreso() {
        return idIngreso;
    }

    public Integer getIdProducto() {
        return idProducto;
    }

    public Integer getIdLote() {
        return idLote;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public int getCantidadRecibida() {
        return cantidadRecibida;
    }

    public Integer getCantidadFaltante() {
        return cantidadFaltante;
    }

    public String getObservacionFaltantes() {
        return observacionFaltantes;
    }

    public LocalDateTime getFechaIngreso() {
        return fechaIngreso;
    }
}
