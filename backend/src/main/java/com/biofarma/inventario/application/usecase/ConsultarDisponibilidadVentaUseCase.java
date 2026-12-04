package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.MedicamentoDisponibilidadResponse;
import com.biofarma.inventario.application.service.ConsultaDisponibilidadMedicamentos;
import com.biofarma.inventario.domain.model.EstadoDisponibilidad;
import com.biofarma.inventario.domain.repository.LoteRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarDisponibilidadVentaUseCase {

    private static final ZoneId ZONA_HORARIA_NEGOCIO = ZoneId.of("America/Lima");

    private final ConsultaDisponibilidadMedicamentos consulta;
    private final LoteRepository lotes;
    private final Clock clock;

    @Autowired
    public ConsultarDisponibilidadVentaUseCase(ConsultaDisponibilidadMedicamentos consulta,
                                               LoteRepository lotes) {
        this(consulta, lotes, Clock.system(ZONA_HORARIA_NEGOCIO));
    }

    public ConsultarDisponibilidadVentaUseCase(ConsultaDisponibilidadMedicamentos consulta,
                                               LoteRepository lotes,
                                               Clock clock) {
        this.consulta = consulta;
        this.lotes = lotes;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<MedicamentoDisponibilidadResponse> ejecutar(String termino) {
        var medicamentos = consulta.ejecutar(termino, null);
        if (medicamentos.isEmpty()) {
            return List.of();
        }

        var ids = medicamentos.stream().map(MedicamentoDisponibilidadResponse::idProducto).toList();
        var stockVigente = lotes.obtenerStockVigente(ids, LocalDate.now(clock));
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
