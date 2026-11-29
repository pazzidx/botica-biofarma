package com.biofarma.inventario.presentation.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.biofarma.inventario.application.dto.IngresoInventarioResponse;
import com.biofarma.inventario.application.dto.RegistrarIngresoRequest;
import com.biofarma.inventario.application.usecase.ListarIngresosInventarioUseCase;
import com.biofarma.inventario.application.usecase.RegistrarIngresoMercaderiaUseCase;
import com.biofarma.inventario.domain.exception.MedicamentoInactivoException;
import com.biofarma.inventario.infrastructure.security.SecurityConfig;
import com.biofarma.inventario.presentation.advice.GlobalExceptionHandler;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = IngresoInventarioController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class IngresoInventarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RegistrarIngresoMercaderiaUseCase registrarIngresoMercaderiaUseCase;

    @MockitoBean
    private ListarIngresosInventarioUseCase listarIngresosInventarioUseCase;

    @Test
    void deberiaRetornarUnauthorizedSinAutenticacion() throws Exception {
        mockMvc.perform(get("/api/v1/inventario/ingresos"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/inventario/ingresos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "TRABAJADORA")
    void deberiaPermitirAccesoATrabajadora() throws Exception {
        when(listarIngresosInventarioUseCase.ejecutar()).thenReturn(List.of(response(null)));
        when(registrarIngresoMercaderiaUseCase.ejecutar(any(RegistrarIngresoRequest.class)))
                .thenReturn(response(25));

        mockMvc.perform(get("/api/v1/inventario/ingresos"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/inventario/ingresos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido())))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADORA")
    void deberiaRegistrarIngresoYRetornar201ConElNuevoStock() throws Exception {
        when(registrarIngresoMercaderiaUseCase.ejecutar(any(RegistrarIngresoRequest.class)))
                .thenReturn(response(25));

        mockMvc.perform(post("/api/v1/inventario/ingresos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idIngreso").value(99))
                .andExpect(jsonPath("$.codigoProducto").value("MED-001"))
                .andExpect(jsonPath("$.numeroLote").value("LOT-2027-A"))
                .andExpect(jsonPath("$.cantidadIngresada").value(5))
                .andExpect(jsonPath("$.cantidadFaltante").value(2))
                .andExpect(jsonPath("$.observacion").value("Faltaron 2 unidades"))
                .andExpect(jsonPath("$.usuarioRegistro").value("admin"))
                .andExpect(jsonPath("$.stockActualResultante").value(25));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADORA")
    void deberiaRechazarPayloadInvalidoCon400() throws Exception {
        String payloadInvalido = """
                {
                  "idProducto": null,
                  "numeroLote": "   ",
                  "cantidadBuenEstado": 0,
                  "fechaVencimiento": "2020-01-01",
                  "cantidadFaltante": -1
                }
                """;

        mockMvc.perform(post("/api/v1/inventario/ingresos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.idProducto").exists())
                .andExpect(jsonPath("$.fieldErrors.numeroLote").exists())
                .andExpect(jsonPath("$.fieldErrors.cantidadBuenEstado").exists())
                .andExpect(jsonPath("$.fieldErrors.fechaVencimiento").exists());

        verify(registrarIngresoMercaderiaUseCase, never()).ejecutar(any());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADORA")
    void deberiaMapearMedicamentoInactivoA409() throws Exception {
        when(registrarIngresoMercaderiaUseCase.ejecutar(any(RegistrarIngresoRequest.class)))
                .thenThrow(new MedicamentoInactivoException("MED-001"));

        mockMvc.perform(post("/api/v1/inventario/ingresos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Medicamento inactivo"));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADORA")
    void deberiaListarElHistorialCon200() throws Exception {
        when(listarIngresosInventarioUseCase.ejecutar()).thenReturn(List.of(response(null)));

        mockMvc.perform(get("/api/v1/inventario/ingresos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numeroLote").value("LOT-2027-A"))
                .andExpect(jsonPath("$[0].fechaVencimiento").value("2027-08-31"))
                .andExpect(jsonPath("$[0].usuarioRegistro").value("admin"));
    }

    private RegistrarIngresoRequest requestValido() {
        return new RegistrarIngresoRequest(
                1,
                "LOT-2027-A",
                5,
                LocalDate.of(2027, 8, 31),
                2,
                "Faltaron 2 unidades"
        );
    }

    private IngresoInventarioResponse response(Integer stockActualResultante) {
        return new IngresoInventarioResponse(
                99,
                1,
                "MED-001",
                "Paracetamol 500mg",
                "LOT-2027-A",
                LocalDate.of(2027, 8, 31),
                5,
                2,
                "Faltaron 2 unidades",
                "admin",
                LocalDateTime.of(2026, 11, 28, 10, 30),
                stockActualResultante
        );
    }
}
