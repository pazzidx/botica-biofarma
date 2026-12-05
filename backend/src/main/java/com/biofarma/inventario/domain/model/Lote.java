package com.biofarma.inventario.domain.model;

import com.biofarma.inventario.domain.exception.DatosIngresoInvalidosException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entidad pura de dominio que representa un lote de medicamento y encapsula las
 * reglas de negocio del registro de ingresos de mercadería (HU-06 / CA-01, CA-03).
 */
public class Lote {

    public static final int MESES_MINIMOS_VIGENCIA_INGRESO = 6;
    public static final String MENSAJE_VIGENCIA_MINIMA =
            "Operación rechazada: El lote debe tener al menos 6 meses de vigencia para ser recibido.";

    private static final int MAX_NUMERO_LOTE_LENGTH = 50;
    private static final int MAX_REGISTRO_SANITARIO_LENGTH = 50;

    private final Integer idLote;
    private final Integer idProducto;
    private final String numeroLote;
    private final String registroSanitario;
    private final LocalDate fechaVencimiento;
    private final int cantidadInicial;
    private final int cantidadActual;
    private final BigDecimal precioCompra;
    private final BigDecimal precioVenta;
    private final LocalDateTime fechaIngreso;

    private Lote(
            Integer idLote,
            Integer idProducto,
            String numeroLote,
            String registroSanitario,
            LocalDate fechaVencimiento,
            int cantidadInicial,
            int cantidadActual,
            BigDecimal precioCompra,
            BigDecimal precioVenta,
            LocalDateTime fechaIngreso
    ) {
        this.idLote = idLote;
        this.idProducto = idProducto;
        this.numeroLote = numeroLote;
        this.registroSanitario = registroSanitario;
        this.fechaVencimiento = fechaVencimiento;
        this.cantidadInicial = cantidadInicial;
        this.cantidadActual = cantidadActual;
        this.precioCompra = precioCompra;
        this.precioVenta = precioVenta;
        this.fechaIngreso = fechaIngreso;
    }

    /**
     * Crea un lote nuevo validando sus invariantes contra la fecha de referencia.
     *
     * @param fechaReferencia fecha actual usada para rechazar lotes vencidos
     */
    public static Lote crearNuevo(
            Integer idProducto,
            String numeroLote,
            String registroSanitario,
            LocalDate fechaVencimiento,
            int cantidadBuenEstado,
            BigDecimal precioCompra,
            BigDecimal precioVenta,
            LocalDate fechaReferencia
    ) {
        if (idProducto == null) {
            throw new DatosIngresoInvalidosException("El medicamento es obligatorio para registrar el ingreso.");
        }
        return new Lote(
                null,
                idProducto,
                validarNumeroLote(numeroLote),
                normalizarOpcional(registroSanitario, MAX_REGISTRO_SANITARIO_LENGTH, "El registro sanitario"),
                validarFechaVencimiento(fechaVencimiento, fechaReferencia),
                validarCantidad(cantidadBuenEstado),
                validarCantidad(cantidadBuenEstado),
                validarPrecio(precioCompra, "El precio de compra"),
                validarPrecio(precioVenta, "El precio de venta"),
                LocalDateTime.now()
        );
    }

    /**
     * Reconstruye un lote existente desde la capa de persistencia.
     */
    public static Lote reconstruir(
            Integer idLote,
            Integer idProducto,
            String numeroLote,
            String registroSanitario,
            LocalDate fechaVencimiento,
            int cantidadInicial,
            int cantidadActual,
            BigDecimal precioCompra,
            BigDecimal precioVenta,
            LocalDateTime fechaIngreso
    ) {
        return new Lote(
                idLote,
                idProducto,
                numeroLote,
                registroSanitario,
                fechaVencimiento,
                cantidadInicial,
                cantidadActual,
                precioCompra,
                precioVenta,
                fechaIngreso
        );
    }

    /**
     * Retorna una copia del lote con la cantidad inicial y disponible incrementadas (HU-06).
     */
    public Lote incrementarCantidad(int cantidadBuenEstado) {
        int cantidadValidada = validarCantidad(cantidadBuenEstado);
        return new Lote(
                this.idLote,
                this.idProducto,
                this.numeroLote,
                this.registroSanitario,
                this.fechaVencimiento,
                this.cantidadInicial + cantidadValidada,
                this.cantidadActual + cantidadValidada,
                this.precioCompra,
                this.precioVenta,
                this.fechaIngreso
        );
    }

    public Lote descontarCantidad(int cantidad) {
        if (cantidad <= 0 || cantidad > cantidadActual) {
            throw new IllegalArgumentException("Cantidad inválida para el lote " + numeroLote);
        }
        return reconstruir(idLote, idProducto, numeroLote, registroSanitario, fechaVencimiento,
                cantidadInicial, cantidadActual - cantidad, precioCompra, precioVenta, fechaIngreso);
    }

    /**
     * Indica si el lote ya está vencido o vence el mismo día de referencia.
     */
    public boolean estaVencido(LocalDate fechaReferencia) {
        return fechaVencimiento == null
                || fechaReferencia == null
                || !fechaVencimiento.isAfter(fechaReferencia);
    }

    /**
     * Indica si el lote cumple con la vigencia mínima de 6 meses completos para ser recibido en un ingreso.
     */
    public boolean cumpleVigenciaMinimaIngreso(LocalDate fechaReferencia) {
        if (fechaVencimiento == null) {
            return false;
        }
        LocalDate referencia = fechaReferencia != null ? fechaReferencia : LocalDate.now();
        return fechaVencimiento.isAfter(referencia.plusMonths(MESES_MINIMOS_VIGENCIA_INGRESO));
    }

    private static String validarNumeroLote(String numeroLote) {
        if (numeroLote == null || numeroLote.isBlank()) {
            throw new DatosIngresoInvalidosException("El número de lote es obligatorio.");
        }
        String normalizado = numeroLote.trim();
        if (normalizado.length() > MAX_NUMERO_LOTE_LENGTH) {
            throw new DatosIngresoInvalidosException(
                    "El número de lote no puede superar los " + MAX_NUMERO_LOTE_LENGTH + " caracteres."
            );
        }
        return normalizado;
    }

    private static LocalDate validarFechaVencimiento(LocalDate fechaVencimiento, LocalDate fechaReferencia) {
        if (fechaVencimiento == null) {
            throw new DatosIngresoInvalidosException("La fecha de vencimiento es obligatoria.");
        }
        LocalDate referencia = fechaReferencia != null ? fechaReferencia : LocalDate.now();
        if (!fechaVencimiento.isAfter(referencia.plusMonths(MESES_MINIMOS_VIGENCIA_INGRESO))) {
            throw new DatosIngresoInvalidosException(MENSAJE_VIGENCIA_MINIMA);
        }
        return fechaVencimiento;
    }

    private static int validarCantidad(int cantidadBuenEstado) {
        if (cantidadBuenEstado <= 0) {
            throw new DatosIngresoInvalidosException(
                    "La cantidad recibida en buen estado debe ser mayor a cero."
            );
        }
        return cantidadBuenEstado;
    }

    private static BigDecimal validarPrecio(BigDecimal precio, String campo) {
        if (precio == null) {
            return null;
        }
        if (precio.compareTo(BigDecimal.ZERO) < 0) {
            throw new DatosIngresoInvalidosException(campo + " no puede ser negativo.");
        }
        return precio;
    }

    private static String normalizarOpcional(String valor, int maxLength, String campo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String normalizado = valor.trim();
        if (normalizado.length() > maxLength) {
            throw new DatosIngresoInvalidosException(
                    campo + " no puede superar los " + maxLength + " caracteres."
            );
        }
        return normalizado;
    }

    public Integer getIdLote() {
        return idLote;
    }

    public Integer getIdProducto() {
        return idProducto;
    }

    public String getNumeroLote() {
        return numeroLote;
    }

    public String getRegistroSanitario() {
        return registroSanitario;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public int getCantidadInicial() {
        return cantidadInicial;
    }

    public int getCantidadActual() {
        return cantidadActual;
    }

    public BigDecimal getPrecioCompra() {
        return precioCompra;
    }

    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }

    public LocalDateTime getFechaIngreso() {
        return fechaIngreso;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Lote that)) return false;
        return Objects.equals(idLote, that.idLote)
                && Objects.equals(numeroLote, that.numeroLote)
                && Objects.equals(idProducto, that.idProducto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idLote, numeroLote, idProducto);
    }
}
