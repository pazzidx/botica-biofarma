package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.LoteFefoResponse;
import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.model.Medicamento;
import com.biofarma.inventario.domain.repository.LoteRepository;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso HU-06: Lista todos los lotes con existencias positivas ordenados por FEFO
 * (fecha de vencimiento ascendente) con su estado de vigencia dinámico (VERDE / AMARILLO / ROJO).
 */
@Service
public class ListarLotesFefoUseCase {

    private final LoteRepository loteRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final Clock clock;

    @Autowired
    public ListarLotesFefoUseCase(
            LoteRepository loteRepository,
            MedicamentoRepository medicamentoRepository
    ) {
        this(loteRepository, medicamentoRepository, Clock.systemDefaultZone());
    }

    public ListarLotesFefoUseCase(
            LoteRepository loteRepository,
            MedicamentoRepository medicamentoRepository,
            Clock clock
    ) {
        this.loteRepository = loteRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<LoteFefoResponse> ejecutar() {
        LocalDate hoy = LocalDate.now(clock);
        LocalDate limiteSeisMeses = hoy.plusMonths(Lote.MESES_MINIMOS_VIGENCIA_INGRESO);

        Map<Integer, Medicamento> medicamentosPorId = medicamentoRepository.findAll()
                .stream()
                .collect(Collectors.toMap(
                        Medicamento::getIdProducto,
                        Function.identity(),
                        (a, b) -> a
                ));

        return loteRepository.listarConStockOrdenadosFefo()
                .stream()
                .filter(lote -> medicamentosPorId.containsKey(lote.getIdProducto()))
                .map(lote -> {
                    Medicamento med = medicamentosPorId.get(lote.getIdProducto());
                    String estadoVigencia = calcularEstadoVigencia(lote.getFechaVencimiento(), hoy, limiteSeisMeses);
                    return new LoteFefoResponse(
                            lote.getIdLote(),
                            med.getIdProducto(),
                            med.getCodigoProducto(),
                            med.getNombreComercial(),
                            med.getPresentacion(),
                            lote.getNumeroLote(),
                            lote.getFechaVencimiento(),
                            lote.getCantidadActual(),
                            estadoVigencia
                    );
                })
                .toList();
    }

    private String calcularEstadoVigencia(LocalDate fechaVencimiento, LocalDate hoy, LocalDate limiteSeisMeses) {
        if (fechaVencimiento == null || !fechaVencimiento.isAfter(hoy)) {
            return "ROJO";
        }
        if (!fechaVencimiento.isAfter(limiteSeisMeses)) {
            return "AMARILLO";
        }
        return "VERDE";
    }
}
