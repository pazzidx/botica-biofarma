package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.IngresoInventarioResponse;
import com.biofarma.inventario.application.dto.RegistrarIngresoRequest;
import com.biofarma.inventario.application.mapper.IngresoInventarioMapper;
import com.biofarma.inventario.domain.exception.DatosIngresoInvalidosException;
import com.biofarma.inventario.domain.exception.LoteDuplicadoException;
import com.biofarma.inventario.domain.exception.MedicamentoInactivoException;
import com.biofarma.inventario.domain.exception.MedicamentoNoEncontradoException;
import com.biofarma.inventario.domain.model.AuthenticatedUser;
import com.biofarma.inventario.domain.model.IngresoInventario;
import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.model.Medicamento;
import com.biofarma.inventario.domain.repository.IngresoInventarioRepository;
import com.biofarma.inventario.domain.repository.LoteRepository;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import com.biofarma.inventario.domain.repository.StockInventarioRepository;
import com.biofarma.inventario.domain.service.AuthenticatedUserProvider;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso para registrar ingresos de mercadería con lotes, vencimientos y
 * faltantes (HU-06 / CA-01, CA-02, CA-03, CA-04 y CA-05).
 */
@Service
public class RegistrarIngresoMercaderiaUseCase {

    private final MedicamentoRepository medicamentoRepository;
    private final LoteRepository loteRepository;
    private final IngresoInventarioRepository ingresoInventarioRepository;
    private final StockInventarioRepository stockInventarioRepository;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final IngresoInventarioMapper mapper;
    private final Clock clock;

    @Autowired
    public RegistrarIngresoMercaderiaUseCase(
            MedicamentoRepository medicamentoRepository,
            LoteRepository loteRepository,
            IngresoInventarioRepository ingresoInventarioRepository,
            StockInventarioRepository stockInventarioRepository,
            AuthenticatedUserProvider authenticatedUserProvider,
            IngresoInventarioMapper mapper
    ) {
        this(
                medicamentoRepository,
                loteRepository,
                ingresoInventarioRepository,
                stockInventarioRepository,
                authenticatedUserProvider,
                mapper,
                Clock.systemDefaultZone()
        );
    }

    public RegistrarIngresoMercaderiaUseCase(
            MedicamentoRepository medicamentoRepository,
            LoteRepository loteRepository,
            IngresoInventarioRepository ingresoInventarioRepository,
            StockInventarioRepository stockInventarioRepository,
            AuthenticatedUserProvider authenticatedUserProvider,
            IngresoInventarioMapper mapper,
            Clock clock
    ) {
        this.medicamentoRepository = medicamentoRepository;
        this.loteRepository = loteRepository;
        this.ingresoInventarioRepository = ingresoInventarioRepository;
        this.stockInventarioRepository = stockInventarioRepository;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.mapper = mapper;
        this.clock = clock;
    }

    /**
     * Registra el ingreso de forma atómica: lote, movimiento y stock se confirman
     * o revierten juntos.
     */
    @Transactional
    public IngresoInventarioResponse ejecutar(RegistrarIngresoRequest request) {
        AuthenticatedUser usuario = authenticatedUserProvider.obtenerUsuarioAutenticado();

        Medicamento medicamento = medicamentoRepository.findById(request.idProducto())
                .orElseThrow(() -> new MedicamentoNoEncontradoException(request.idProducto()));
        if (!medicamento.isActivo()) {
            throw new MedicamentoInactivoException(medicamento.getCodigoProducto());
        }

        LocalDate hoy = LocalDate.now(clock);
        int cantidadBuenEstado = request.cantidadBuenEstado();

        Lote lote = loteRepository.buscarPorNumeroLote(request.numeroLote())
                .map(existente -> acumularEnLote(existente, medicamento, cantidadBuenEstado, hoy))
                .orElseGet(() -> Lote.crearNuevo(
                        medicamento.getIdProducto(),
                        request.numeroLote(),
                        null,
                        request.fechaVencimiento(),
                        cantidadBuenEstado,
                        null,
                        medicamento.getPrecioVenta(),
                        hoy
                ));

        Lote loteGuardado = loteRepository.save(lote);

        IngresoInventario ingreso = IngresoInventario.registrar(
                medicamento.getIdProducto(),
                loteGuardado.getIdLote(),
                usuario.idUsuario(),
                cantidadBuenEstado,
                request.cantidadFaltante(),
                request.observacionFaltantes()
        );
        IngresoInventario ingresoGuardado = ingresoInventarioRepository.save(ingreso);

        int filasActualizadas = stockInventarioRepository.incrementarStock(
                medicamento.getIdProducto(),
                cantidadBuenEstado
        );
        if (filasActualizadas == 0) {
            throw new MedicamentoNoEncontradoException(medicamento.getIdProducto());
        }

        int stockActual = stockInventarioRepository.obtenerStockActual(medicamento.getIdProducto());

        return mapper.toResponse(
                ingresoGuardado,
                loteGuardado,
                medicamento,
                usuario.codigoUsuario(),
                stockActual
        );
    }

    private Lote acumularEnLote(Lote existente, Medicamento medicamento, int cantidadBuenEstado, LocalDate hoy) {
        if (!medicamento.getIdProducto().equals(existente.getIdProducto())) {
            throw new LoteDuplicadoException(existente.getNumeroLote());
        }
        if (existente.estaVencido(hoy)) {
            throw new DatosIngresoInvalidosException(
                    "El lote " + existente.getNumeroLote()
                            + " está vencido y no admite nuevos ingresos de mercadería."
            );
        }
        return existente.incrementarCantidad(cantidadBuenEstado);
    }
}
