package com.biofarma.inventario.application.usecase;

import com.biofarma.inventario.application.dto.RegistrarVentaRequest;
import com.biofarma.inventario.application.dto.VentaDetalleResponse;
import com.biofarma.inventario.application.mapper.VentaMapper;
import com.biofarma.inventario.application.service.GeneradorNumeroTicket;
import com.biofarma.inventario.domain.exception.DatosVentaInvalidosException;
import com.biofarma.inventario.domain.exception.MedicamentoNoEncontradoException;
import com.biofarma.inventario.domain.exception.StockInsuficienteException;
import com.biofarma.inventario.domain.model.ConstanciaReceta;
import com.biofarma.inventario.domain.model.DetalleVenta;
import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.domain.model.Venta;
import com.biofarma.inventario.domain.repository.LoteRepository;
import com.biofarma.inventario.domain.repository.MedicamentoRepository;
import com.biofarma.inventario.domain.repository.StockInventarioRepository;
import com.biofarma.inventario.domain.repository.VentaRepository;
import com.biofarma.inventario.domain.service.AuthenticatedUserProvider;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrarVentaUseCase {

    private static final ZoneId ZONA_HORARIA_NEGOCIO = ZoneId.of("America/Lima");
    private static final BigDecimal TOTAL_MAXIMO = new BigDecimal("99999999.99");
    private static final String ESTADO_VENTA_COMPLETADA = "COMPLETADA";

    private final MedicamentoRepository medicamentos;
    private final LoteRepository lotes;
    private final StockInventarioRepository inventario;
    private final VentaRepository ventas;
    private final AuthenticatedUserProvider autenticacion;
    private final VentaMapper mapper;
    private final GeneradorNumeroTicket generadorNumeroTicket;
    private final Clock clock;

    @Autowired
    public RegistrarVentaUseCase(MedicamentoRepository medicamentos, LoteRepository lotes,
                                StockInventarioRepository inventario, VentaRepository ventas,
                                AuthenticatedUserProvider autenticacion, VentaMapper mapper,
                                GeneradorNumeroTicket generadorNumeroTicket) {
        this(medicamentos, lotes, inventario, ventas, autenticacion, mapper,
                generadorNumeroTicket, Clock.system(ZONA_HORARIA_NEGOCIO));
    }

    public RegistrarVentaUseCase(MedicamentoRepository medicamentos, LoteRepository lotes,
                                StockInventarioRepository inventario, VentaRepository ventas,
                                AuthenticatedUserProvider autenticacion, VentaMapper mapper) {
        this(medicamentos, lotes, inventario, ventas, autenticacion, mapper,
                new GeneradorNumeroTicket(), Clock.system(ZONA_HORARIA_NEGOCIO));
    }

    public RegistrarVentaUseCase(MedicamentoRepository medicamentos, LoteRepository lotes,
                                StockInventarioRepository inventario, VentaRepository ventas,
                                AuthenticatedUserProvider autenticacion, VentaMapper mapper,
                                Clock clock) {
        this(medicamentos, lotes, inventario, ventas, autenticacion, mapper,
                new GeneradorNumeroTicket(), clock);
    }

    public RegistrarVentaUseCase(MedicamentoRepository medicamentos, LoteRepository lotes,
                                StockInventarioRepository inventario, VentaRepository ventas,
                                AuthenticatedUserProvider autenticacion, VentaMapper mapper,
                                GeneradorNumeroTicket generadorNumeroTicket, Clock clock) {
        this.medicamentos = medicamentos;
        this.lotes = lotes;
        this.inventario = inventario;
        this.ventas = ventas;
        this.autenticacion = autenticacion;
        this.mapper = mapper;
        this.generadorNumeroTicket = generadorNumeroTicket;
        this.clock = clock;
    }

    @Transactional
    public VentaDetalleResponse ejecutar(RegistrarVentaRequest request) {
        var usuario = autenticacion.obtenerUsuarioAutenticado();
        var cantidades = new TreeMap<Integer, Long>();
        for (var item : request.items()) {
            int cantidad = item.cantidad().intValueExact();
            if (cantidad <= 0) {
                throw new DatosVentaInvalidosException("La cantidad debe ser mayor que cero.");
            }
            cantidades.merge(item.idProducto(), (long) cantidad, Long::sum);
        }

        LocalDateTime fecha = LocalDateTime.now(clock);
        List<DetalleVenta> detalles = new ArrayList<>();
        // El orden de productos es estable para ventas con carritos superpuestos.
        ConstanciaReceta constancia = null;
        for (var item : cantidades.entrySet()) {
            constancia = descontar(item.getKey(), item.getValue(), fecha.toLocalDate(), detalles, request, constancia);
        }
        BigDecimal total = detalles.stream().map(DetalleVenta::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(TOTAL_MAXIMO) > 0) {
            throw new DatosVentaInvalidosException("El total supera el importe máximo de una venta.");
        }
        Venta venta = new Venta(null, generadorNumeroTicket.generar(), usuario.idUsuario(), usuario.codigoUsuario(),
                null, fecha, total, ESTADO_VENTA_COMPLETADA, detalles, constancia);
        return mapper.toDetalleResponse(ventas.guardar(venta));
    }

    private ConstanciaReceta descontar(Integer id, long cantidad, LocalDate hoy, List<DetalleVenta> detalles,
                                        RegistrarVentaRequest request, ConstanciaReceta constancia) {
        List<Lote> vigentes = lotes.listarVigentesFefo(id, hoy);
        var medicamento = medicamentos.findById(id)
                .orElseThrow(() -> new MedicamentoNoEncontradoException(id));
        if (!medicamento.isActivo()) {
            throw new DatosVentaInvalidosException("El medicamento " + medicamento.getNombreComercial()
                    + " está inactivo.");
        }

        if (medicamento.isRequiereReceta() && constancia == null) {
            constancia = new ConstanciaReceta(request.codigoReceta(), request.observacionReceta());
        }

        long stockLotes = vigentes.stream().mapToLong(Lote::getCantidadActual).sum();
        int disponible = (int) Math.min(inventario.obtenerStockActual(id), stockLotes);
        if (cantidad > disponible) {
            throw new StockInsuficienteException(medicamento.getNombreComercial(), disponible);
        }
        if (inventario.decrementarStock(id, (int) cantidad) == 0) {
            if (medicamentos.findById(id).filter(actual -> !actual.isActivo()).isPresent()) {
                throw new DatosVentaInvalidosException("El medicamento " + medicamento.getNombreComercial()
                        + " está inactivo.");
            }
            int saldoActual = (int) Math.min(inventario.obtenerStockActual(id), stockLotes);
            throw new StockInsuficienteException(medicamento.getNombreComercial(), saldoActual);
        }

        int pendiente = (int) cantidad;
        BigDecimal precio = medicamento.getPrecioVenta();
        for (Lote lote : vigentes) {
            int unidades = Math.min(pendiente, lote.getCantidadActual());
            lotes.save(lote.descontarCantidad(unidades));
            detalles.add(new DetalleVenta(null, lote.getIdLote(), medicamento.getNombreComercial(),
                    lote.getNumeroLote(), unidades, precio, precio.multiply(BigDecimal.valueOf(unidades))));
            pendiente -= unidades;
            if (pendiente == 0) {
                break;
            }
        }
        return constancia;
    }
}
