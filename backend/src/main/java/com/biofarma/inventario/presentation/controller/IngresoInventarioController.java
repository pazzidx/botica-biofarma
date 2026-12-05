package com.biofarma.inventario.presentation.controller;

import com.biofarma.inventario.application.dto.IngresoInventarioResponse;
import com.biofarma.inventario.application.dto.RegistrarIngresoRequest;
import com.biofarma.inventario.application.dto.ResumenIngresosHoyResponse;
import com.biofarma.inventario.application.usecase.ListarIngresosInventarioUseCase;
import com.biofarma.inventario.application.usecase.RegistrarIngresoMercaderiaUseCase;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST delgado para el registro y consulta de ingresos de mercadería
 * (HU-06). Accesible para ADMINISTRADORA y TRABAJADORA (alta de nuevo medicamento
 * restringida a ADMINISTRADORA en el caso de uso).
 */
@RestController
@RequestMapping({"/api/v1/inventario/ingresos", "/api/v1/ingresos"})
@PreAuthorize("hasAnyRole('ADMINISTRADORA', 'TRABAJADORA')")
public class IngresoInventarioController {

    private final RegistrarIngresoMercaderiaUseCase registrarIngresoMercaderiaUseCase;
    private final ListarIngresosInventarioUseCase listarIngresosInventarioUseCase;

    public IngresoInventarioController(
            RegistrarIngresoMercaderiaUseCase registrarIngresoMercaderiaUseCase,
            ListarIngresosInventarioUseCase listarIngresosInventarioUseCase
    ) {
        this.registrarIngresoMercaderiaUseCase = registrarIngresoMercaderiaUseCase;
        this.listarIngresosInventarioUseCase = listarIngresosInventarioUseCase;
    }

    @PostMapping
    public ResponseEntity<IngresoInventarioResponse> registrar(
            @Valid @RequestBody RegistrarIngresoRequest request
    ) {
        IngresoInventarioResponse response = registrarIngresoMercaderiaUseCase.ejecutar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<IngresoInventarioResponse>> listar() {
        return ResponseEntity.ok(listarIngresosInventarioUseCase.ejecutar());
    }

    @GetMapping("/resumen-hoy")
    public ResponseEntity<ResumenIngresosHoyResponse> obtenerResumenHoy() {
        return ResponseEntity.ok(listarIngresosInventarioUseCase.obtenerResumenHoy());
    }
}
