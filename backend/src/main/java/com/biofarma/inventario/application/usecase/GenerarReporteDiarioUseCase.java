package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.ReporteDiarioResponse;
import com.biofarma.inventario.application.mapper.ReporteDiarioMapper;
import com.biofarma.inventario.domain.exception.FechaReporteInvalidaException;
import com.biofarma.inventario.domain.model.Medicamento;
import com.biofarma.inventario.domain.model.ReporteDiario;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import com.biofarma.inventario.domain.repository.StockInventarioRepository;
import com.biofarma.inventario.domain.repository.VentaRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso HU-12: Genera el reporte diario consolidado de ventas e inventario vigente al cierre.
 */
@Service
public class GenerarReporteDiarioUseCase {

    private static final ZoneId ZONA_HORARIA_NEGOCIO = ZoneId.of("America/Lima");
    private static final Pattern FECHA_ISO_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final DateTimeFormatter FECHA_STRICT_FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private final VentaRepository ventaRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final StockInventarioRepository stockInventarioRepository;
    private final ReporteDiarioMapper reporteDiarioMapper;
    private final Clock clock;

    @Autowired
    public GenerarReporteDiarioUseCase(
            VentaRepository ventaRepository,
            MedicamentoRepository medicamentoRepository,
            StockInventarioRepository stockInventarioRepository,
            ReporteDiarioMapper reporteDiarioMapper
    ) {
        this(
                ventaRepository,
                medicamentoRepository,
                stockInventarioRepository,
                reporteDiarioMapper,
                Clock.system(ZONA_HORARIA_NEGOCIO)
        );
    }

    public GenerarReporteDiarioUseCase(
            VentaRepository ventaRepository,
            MedicamentoRepository medicamentoRepository,
            StockInventarioRepository stockInventarioRepository,
            ReporteDiarioMapper reporteDiarioMapper,
            Clock clock
    ) {
        this.ventaRepository = ventaRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.stockInventarioRepository = stockInventarioRepository;
        this.reporteDiarioMapper = reporteDiarioMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ReporteDiarioResponse ejecutar() {
        return ejecutar((String) null);
    }

    @Transactional(readOnly = true)
    public ReporteDiarioResponse ejecutar(String fechaTexto) {
        LocalDate fechaConsultada = parsearFecha(fechaTexto);
        return ejecutar(fechaConsultada);
    }

    @Transactional(readOnly = true)
    public ReporteDiarioResponse ejecutar(LocalDate fechaConsultada) {
        LocalDate fecha = fechaConsultada != null ? fechaConsultada : LocalDate.now(clock);
        LocalDateTime inicioDia = fecha.atStartOfDay();
        LocalDateTime inicioDiaSiguiente = fecha.plusDays(1).atStartOfDay();

        List<Venta> ventasDelDia = ventaRepository.listarPorRangoFecha(inicioDia, inicioDiaSiguiente);
        List<Medicamento> medicamentosActivos = medicamentoRepository.findByActivo(true);

        Map<Integer, Integer> stockPorProducto = medicamentosActivos.isEmpty()
                ? Map.of()
                : stockInventarioRepository.obtenerStockActualPorProductos(
                        medicamentosActivos.stream()
                                .map(Medicamento::getIdProducto)
                                .toList()
                );

        ReporteDiario reporte = ReporteDiario.consolidar(
                fecha,
                ventasDelDia,
                medicamentosActivos,
                stockPorProducto
        );
        return reporteDiarioMapper.toResponse(reporte);
    }

    private LocalDate parsearFecha(String fechaTexto) {
        if (fechaTexto == null || fechaTexto.isBlank()) {
            return LocalDate.now(clock);
        }
        String normalizada = fechaTexto.trim();
        if (!FECHA_ISO_PATTERN.matcher(normalizada).matches()) {
            throw new FechaReporteInvalidaException(
                    "El formato de fecha es inválido. Use el formato YYYY-MM-DD (ejemplo: 2026-11-29)."
            );
        }
        try {
            return LocalDate.parse(normalizada, FECHA_STRICT_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new FechaReporteInvalidaException(
                    "La fecha '" + normalizada + "' no es una fecha calendario válida. Use el formato YYYY-MM-DD."
            );
        }
    }
}
