package com.biofarma.inventario.presentation.controller;

import com.biofarma.inventario.application.dto.AlertasInventarioResponse;
import com.biofarma.inventario.application.usecase.ObtenerAlertasInventarioUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST delgado para consultar alertas preventivas de inventario (HU-07).
 * Accesible para ADMINISTRADORA y TRABAJADORA.
 */
@RestController
@RequestMapping("/api/v1/inventario/alertas")
@PreAuthorize("hasAnyRole('ADMINISTRADORA', 'TRABAJADORA')")
public class AlertaInventarioController {

    private final ObtenerAlertasInventarioUseCase obtenerAlertasInventarioUseCase;

    public AlertaInventarioController(ObtenerAlertasInventarioUseCase obtenerAlertasInventarioUseCase) {
        this.obtenerAlertasInventarioUseCase = obtenerAlertasInventarioUseCase;
    }

    @GetMapping
    public ResponseEntity<AlertasInventarioResponse> obtenerAlertas() {
        return ResponseEntity.ok(obtenerAlertasInventarioUseCase.ejecutar());
    }
}
