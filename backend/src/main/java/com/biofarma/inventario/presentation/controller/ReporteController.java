package com.biofarma.inventario.presentation.controller;

import com.biofarma.inventario.application.dto.ReporteDiarioResponse;
import com.biofarma.inventario.application.usecase.GenerarReporteDiarioUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST delgado para reportes diarios consolidados de ventas e inventario (HU-12).
 * Accesible exclusivamente para el rol ADMINISTRADORA.
 */
@RestController
@RequestMapping("/api/v1/reportes")
@PreAuthorize("hasRole('ADMINISTRADORA')")
public class ReporteController {

    private final GenerarReporteDiarioUseCase generarReporteDiarioUseCase;

    public ReporteController(GenerarReporteDiarioUseCase generarReporteDiarioUseCase) {
        this.generarReporteDiarioUseCase = generarReporteDiarioUseCase;
    }

    @GetMapping("/diario")
    public ResponseEntity<ReporteDiarioResponse> obtenerReporteDiario(
            @RequestParam(name = "fecha", required = false) String fecha
    ) {
        return ResponseEntity.ok(generarReporteDiarioUseCase.ejecutar(fecha));
    }
}
