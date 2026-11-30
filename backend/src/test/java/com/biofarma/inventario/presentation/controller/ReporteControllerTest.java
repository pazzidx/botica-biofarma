package com.biofarma.inventario.presentation.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.biofarma.inventario.application.dto.InventarioCierreDTO;
import com.biofarma.inventario.application.dto.ReporteDiarioResponse;
import com.biofarma.inventario.application.dto.ResumenTrabajadoraReporteDTO;
import com.biofarma.inventario.application.usecase.GenerarReporteDiarioUseCase;
import com.biofarma.inventario.domain.exception.FechaReporteInvalidaException;
import com.biofarma.inventario.infrastructure.security.SecurityConfig;
import com.biofarma.inventario.presentation.advice.GlobalExceptionHandler;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReporteController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ReporteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GenerarReporteDiarioUseCase generarReporteDiarioUseCase;

    @Test
    void deberiaRetornar401SinToken() throws Exception {
        mockMvc.perform(get("/api/v1/reportes/diario"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(username = "trab01", roles = "TRABAJADORA")
    void deberiaRetornar403ParaTrabajadora() throws Exception {
        mockMvc.perform(get("/api/v1/reportes/diario"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRADORA")
    void deberiaRetornar200ParaAdministradora() throws Exception {
        when(generarReporteDiarioUseCase.ejecutar("2026-11-29")).thenReturn(
                new ReporteDiarioResponse(
                        LocalDate.of(2026, 11, 29),
                        new BigDecimal("125.50"),
                        7,
                        3,
                        1,
                        List.of(new ResumenTrabajadoraReporteDTO(
                                2, "trab01", "Lucia Gomez", 3, new BigDecimal("125.50")
                        )),
                        List.of(new InventarioCierreDTO(
                                1, "MED-001", "Paracetamol 500mg", "Caja x 20",
                                new BigDecimal("12.50"), 4, 10, "Stock Bajo"
                        ))
                )
        );

        mockMvc.perform(get("/api/v1/reportes/diario").param("fecha", "2026-11-29"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaConsultada").value("2026-11-29"))
                .andExpect(jsonPath("$.totalVendidoSoles").value(125.50))
                .andExpect(jsonPath("$.totalUnidadesVendidas").value(7))
                .andExpect(jsonPath("$.cantidadVentas").value(3))
                .andExpect(jsonPath("$.desgloseTrabajadoras[0].codigoUsuario").value("trab01"))
                .andExpect(jsonPath("$.inventarioCierre[0].estado").value("Stock Bajo"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRADORA")
    void deberiaRetornar400CuandoFechaTieneFormatoInvalido() throws Exception {
        when(generarReporteDiarioUseCase.ejecutar("2026-02-30"))
                .thenThrow(new FechaReporteInvalidaException(
                        "La fecha '2026-02-30' no es una fecha calendario válida. Use el formato YYYY-MM-DD."
                ));

        mockMvc.perform(get("/api/v1/reportes/diario").param("fecha", "2026-02-30"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Fecha inválida"))
                .andExpect(jsonPath("$.fieldErrors.fecha").exists());
    }
}
