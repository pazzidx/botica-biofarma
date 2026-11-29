package com.biofarma.inventario.presentation.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.biofarma.inventario.application.dto.AlertasInventarioResponse;
import com.biofarma.inventario.application.usecase.ObtenerAlertasInventarioUseCase;
import com.biofarma.inventario.infrastructure.security.SecurityConfig;
import com.biofarma.inventario.presentation.advice.GlobalExceptionHandler;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AlertaInventarioController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AlertaInventarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ObtenerAlertasInventarioUseCase obtenerAlertasInventarioUseCase;

    @Test
    void deberiaRetornarUnauthorizedSinToken() throws Exception {
        mockMvc.perform(get("/api/v1/inventario/alertas"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "TRABAJADORA")
    void deberiaPermitirAccesoATrabajadora() throws Exception {
        when(obtenerAlertasInventarioUseCase.ejecutar()).thenReturn(
                new AlertasInventarioResponse(
                        LocalDate.of(2026, 11, 28),
                        0, 0, 0, 0, 0, 0,
                        List.of(),
                        List.of()
                )
        );

        mockMvc.perform(get("/api/v1/inventario/alertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAlertas").value(0));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADORA")
    void deberiaRetornarAlertasConsolidadasParaAdministradora() throws Exception {
        when(obtenerAlertasInventarioUseCase.ejecutar()).thenReturn(
                new AlertasInventarioResponse(
                        LocalDate.of(2026, 11, 28),
                        0, 0, 0, 0, 0, 0,
                        List.of(),
                        List.of()
                )
        );

        mockMvc.perform(get("/api/v1/inventario/alertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAlertas").value(0));
    }
}
