package com.biofarma.inventario.presentation.controller;

import com.biofarma.inventario.application.dto.MedicamentoDisponibilidadResponse;
import com.biofarma.inventario.application.dto.RegistrarVentaRequest;
import com.biofarma.inventario.application.dto.TicketVentaResponse;
import com.biofarma.inventario.application.dto.VentaDetalleResponse;
import com.biofarma.inventario.application.dto.VentaResumenResponse;
import com.biofarma.inventario.application.usecase.ConsultarDisponibilidadVentaUseCase;
import com.biofarma.inventario.application.usecase.ListarHistorialVentasUseCase;
import com.biofarma.inventario.application.usecase.ObtenerDetalleVentaUseCase;
import com.biofarma.inventario.application.usecase.ObtenerTicketVentaUseCase;
import com.biofarma.inventario.application.usecase.RegistrarVentaUseCase;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST delgado para consulta de historial y detalle de ventas (HU-03).
 * La identidad y rol se obtienen siempre del token JWT en el servidor, ignorando parámetros del cliente.
 */
@RestController
@RequestMapping({"/api/v1/ventas", "/api/ventas"})
public class VentaController {

    private final ListarHistorialVentasUseCase listarHistorialVentasUseCase;
    private final ObtenerDetalleVentaUseCase obtenerDetalleVentaUseCase;
    private final RegistrarVentaUseCase registrarVentaUseCase;
    private final ConsultarDisponibilidadVentaUseCase consultarDisponibilidadVentaUseCase;
    private final ObtenerTicketVentaUseCase obtenerTicketVentaUseCase;

    public VentaController(
            ListarHistorialVentasUseCase listarHistorialVentasUseCase,
            ObtenerDetalleVentaUseCase obtenerDetalleVentaUseCase,
            RegistrarVentaUseCase registrarVentaUseCase,
            ConsultarDisponibilidadVentaUseCase consultarDisponibilidadVentaUseCase,
            ObtenerTicketVentaUseCase obtenerTicketVentaUseCase
    ) {
        this.listarHistorialVentasUseCase = listarHistorialVentasUseCase;
        this.obtenerDetalleVentaUseCase = obtenerDetalleVentaUseCase;
        this.registrarVentaUseCase = registrarVentaUseCase;
        this.consultarDisponibilidadVentaUseCase = consultarDisponibilidadVentaUseCase;
        this.obtenerTicketVentaUseCase = obtenerTicketVentaUseCase;
    }

    @GetMapping("/disponibilidad")
    @PreAuthorize("hasAnyRole('ADMINISTRADORA', 'TRABAJADORA')")
    public ResponseEntity<List<MedicamentoDisponibilidadResponse>> consultarDisponibilidad(
            @RequestParam String termino) {
        return ResponseEntity.ok(consultarDisponibilidadVentaUseCase.ejecutar(termino));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADORA', 'TRABAJADORA')")
    public ResponseEntity<VentaDetalleResponse> registrar(@Valid @RequestBody RegistrarVentaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrarVentaUseCase.ejecutar(request));
    }

    @GetMapping("/historial")
    @PreAuthorize("hasAnyRole('ADMINISTRADORA', 'TRABAJADORA')")
    public ResponseEntity<List<VentaResumenResponse>> listarHistorial(
            @RequestParam(name = "idUsuario", required = false) Integer idUsuario
    ) {
        return ResponseEntity.ok(listarHistorialVentasUseCase.ejecutar(idUsuario));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADORA', 'TRABAJADORA')")
    public ResponseEntity<VentaDetalleResponse> obtenerDetalle(@PathVariable Integer id) {
        return ResponseEntity.ok(obtenerDetalleVentaUseCase.ejecutar(id));
    }

    @GetMapping("/{id}/ticket")
    @PreAuthorize("hasAnyRole('ADMINISTRADORA', 'TRABAJADORA')")
    public ResponseEntity<TicketVentaResponse> obtenerTicket(@PathVariable Integer id) {
        return ResponseEntity.ok(obtenerTicketVentaUseCase.ejecutar(id));
    }
}
