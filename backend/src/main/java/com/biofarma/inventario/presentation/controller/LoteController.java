package com.biofarma.inventario.presentation.controller;

import com.biofarma.inventario.application.dto.LoteFefoResponse;
import com.biofarma.inventario.application.usecase.ListarLotesFefoUseCase;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para consultar lotes con stock positivo ordenados por FEFO (HU-06).
 */
@RestController
@RequestMapping("/api/v1/lotes")
@PreAuthorize("hasAnyRole('ADMINISTRADORA', 'TRABAJADORA')")
public class LoteController {

    private final ListarLotesFefoUseCase listarLotesFefoUseCase;

    public LoteController(ListarLotesFefoUseCase listarLotesFefoUseCase) {
        this.listarLotesFefoUseCase = listarLotesFefoUseCase;
    }

    @GetMapping("/fefo")
    public ResponseEntity<List<LoteFefoResponse>> listarFefo() {
        return ResponseEntity.ok(listarLotesFefoUseCase.ejecutar());
    }
}
