package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.MedicamentoDisponibilidadResponse;
import com.biofarma.inventario.domain.model.EstadoDisponibilidad;
import com.biofarma.inventario.domain.repository.LoteRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarDisponibilidadVentaUseCase {

    private final ConsultarDisponibilidadMedicamentosUseCase consulta;
    private final LoteRepository lotes;

    public ConsultarDisponibilidadVentaUseCase(ConsultarDisponibilidadMedicamentosUseCase consulta,
                                               LoteRepository lotes) {
        this.consulta = consulta;
        this.lotes = lotes;
    }

    @Transactional(readOnly = true)
    public List<MedicamentoDisponibilidadResponse> ejecutar(String termino) {
        var medicamentos = consulta.ejecutar(termino, null);
        if (medicamentos.isEmpty()) {
            return List.of();
        }

        var ids = medicamentos.stream().map(MedicamentoDisponibilidadResponse::idProducto).toList();
        var stockVigente = lotes.obtenerStockVigente(ids, LocalDate.now(ZoneId.of("America/Lima")));
        return medicamentos.stream().map(medicamento -> {
            int stock = (int) Math.min(medicamento.stockActual(),
                    stockVigente.getOrDefault(medicamento.idProducto(), 0L));
            var estado = stock > 0 ? EstadoDisponibilidad.DISPONIBLE : EstadoDisponibilidad.AGOTADO;
            return new MedicamentoDisponibilidadResponse(medicamento.idProducto(), medicamento.codigoProducto(),
                    medicamento.nombreComercial(), medicamento.principioActivo(), medicamento.presentacion(),
                    medicamento.laboratorio(), medicamento.precioVenta(), stock, medicamento.requiereReceta(),
                    estado.name(), stock > 0);
        }).toList();
    }
}
