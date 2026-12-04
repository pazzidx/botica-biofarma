package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.AlertaStockResponse;
import com.biofarma.inventario.application.dto.AlertaVencimientoResponse;
import com.biofarma.inventario.application.dto.AlertasInventarioResponse;
import com.biofarma.inventario.application.mapper.AlertaInventarioMapper;
import com.biofarma.inventario.domain.model.AlertaStockMinimo;
import com.biofarma.inventario.domain.model.AlertaVencimientoLote;
import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.model.Medicamento;
import com.biofarma.inventario.domain.model.NivelAlertaVencimiento;
import com.biofarma.inventario.domain.repository.LoteRepository;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import com.biofarma.inventario.domain.repository.StockInventarioRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso HU-07: Consolida las alertas preventivas de stock mínimo y lotes
 * vencidos o próximos a vencer (30, 15 y 7 días).
 */
@Service
public class ObtenerAlertasInventarioUseCase {

    private final MedicamentoRepository medicamentoRepository;
    private final StockInventarioRepository stockInventarioRepository;
    private final LoteRepository loteRepository;
    private final AlertaInventarioMapper mapper;
    private final Clock clock;

    @Autowired
    public ObtenerAlertasInventarioUseCase(
            MedicamentoRepository medicamentoRepository,
            StockInventarioRepository stockInventarioRepository,
            LoteRepository loteRepository,
            AlertaInventarioMapper mapper
    ) {
        this(
                medicamentoRepository,
                stockInventarioRepository,
                loteRepository,
                mapper,
                Clock.systemDefaultZone()
        );
    }

    public ObtenerAlertasInventarioUseCase(
            MedicamentoRepository medicamentoRepository,
            StockInventarioRepository stockInventarioRepository,
            LoteRepository loteRepository,
            AlertaInventarioMapper mapper,
            Clock clock
    ) {
        this.medicamentoRepository = medicamentoRepository;
        this.stockInventarioRepository = stockInventarioRepository;
        this.loteRepository = loteRepository;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AlertasInventarioResponse ejecutar() {
        return ejecutar(LocalDate.now(clock));
    }

    /**
     * Variante parametrizable por fecha para facilitar pruebas determinísticas de límites.
     */
    @Transactional(readOnly = true)
    public AlertasInventarioResponse ejecutar(LocalDate fechaReferencia) {
        LocalDate hoy = fechaReferencia != null ? fechaReferencia : LocalDate.now(clock);
        LocalDate fechaCorte = hoy.plusDays(NivelAlertaVencimiento.VENTANA_MAXIMA_DIAS);

        List<Medicamento> medicamentosActivos = medicamentoRepository.findByActivo(true);
        Map<Integer, Medicamento> medicamentosPorId = medicamentosActivos.stream()
                .collect(Collectors.toMap(
                        Medicamento::getIdProducto,
                        Function.identity(),
                        (a, b) -> a
                ));

        List<AlertaStockResponse> alertasStock = evaluarAlertasStock(medicamentosActivos);
        List<AlertaVencimientoLote> alertasVencimientoDominio = evaluarAlertasVencimiento(
                medicamentosPorId,
                hoy,
                fechaCorte
        );

        List<AlertaVencimientoResponse> alertasVencimiento = alertasVencimientoDominio.stream()
                .map(mapper::toVencimientoResponse)
                .toList();

        int vencidos = contarPorNivel(alertasVencimientoDominio, NivelAlertaVencimiento.VENCIDO);
        int proximo7 = contarPorNivel(alertasVencimientoDominio, NivelAlertaVencimiento.PROXIMO_7_DIAS);
        int proximo15 = contarPorNivel(alertasVencimientoDominio, NivelAlertaVencimiento.PROXIMO_15_DIAS);
        int proximo30 = contarPorNivel(alertasVencimientoDominio, NivelAlertaVencimiento.PROXIMO_30_DIAS);

        return new AlertasInventarioResponse(
                hoy,
                alertasStock.size() + alertasVencimiento.size(),
                alertasStock.size(),
                vencidos,
                proximo7,
                proximo15,
                proximo30,
                alertasStock,
                alertasVencimiento
        );
    }

    private List<AlertaStockResponse> evaluarAlertasStock(List<Medicamento> medicamentosActivos) {
        if (medicamentosActivos.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = medicamentosActivos.stream()
                .map(Medicamento::getIdProducto)
                .toList();
        Map<Integer, Integer> stockPorProducto = stockInventarioRepository.obtenerStockActualPorProductos(ids);

        return medicamentosActivos.stream()
                .map(med -> AlertaStockMinimo.evaluar(med, stockPorProducto.getOrDefault(med.getIdProducto(), 0)))
                .flatMap(Optional::stream)
                .sorted(Comparator
                        .comparing(AlertaStockMinimo::agotado).reversed()
                        .thenComparingInt(AlertaStockMinimo::stockActual)
                        .thenComparing(AlertaStockMinimo::nombreComercial, String.CASE_INSENSITIVE_ORDER))
                .map(mapper::toStockResponse)
                .toList();
    }

    private List<AlertaVencimientoLote> evaluarAlertasVencimiento(
            Map<Integer, Medicamento> medicamentosPorId,
            LocalDate hoy,
            LocalDate fechaCorte
    ) {
        if (medicamentosPorId.isEmpty()) {
            return List.of();
        }
        List<Lote> lotesCandidatos = loteRepository.listarConStockVencimientoHasta(fechaCorte);
        return lotesCandidatos.stream()
                .map(lote -> AlertaVencimientoLote.evaluar(
                        lote,
                        medicamentosPorId.get(lote.getIdProducto()),
                        hoy
                ))
                .flatMap(Optional::stream)
                .sorted(Comparator
                        .comparingInt((AlertaVencimientoLote a) -> a.nivelAlerta().prioridad())
                        .thenComparing(AlertaVencimientoLote::fechaVencimiento)
                        .thenComparing(AlertaVencimientoLote::nombreComercial, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private int contarPorNivel(List<AlertaVencimientoLote> alertas, NivelAlertaVencimiento nivel) {
        return (int) alertas.stream()
                .filter(alerta -> alerta.nivelAlerta() == nivel)
                .count();
    }
}
