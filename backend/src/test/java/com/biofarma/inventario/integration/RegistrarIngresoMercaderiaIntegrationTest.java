package com.biofarma.inventario.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.biofarma.inventario.domain.model.Lote;
import com.biofarma.inventario.infrastructure.persistence.entity.LoteEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.ProductoEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.RolEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.UsuarioEntity;
import com.biofarma.inventario.infrastructure.persistence.repository.LoteRepositoryAdapter;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataIngresoInventarioRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataLoteRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataProductoRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataRolRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataUsuarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Pruebas de integración de HU-06 sobre H2 (MSSQLServer mode): registro atómico
 * de ingresos, trazabilidad y rechazo de lotes de otro medicamento.
 */
@SpringBootTest
class RegistrarIngresoMercaderiaIntegrationTest {

    private static final AtomicInteger SECUENCIA = new AtomicInteger();

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private SpringDataRolRepository springDataRolRepository;

    @Autowired
    private SpringDataUsuarioRepository springDataUsuarioRepository;

    @Autowired
    private SpringDataProductoRepository springDataProductoRepository;

    @Autowired
    private SpringDataLoteRepository springDataLoteRepository;

    @Autowired
    private SpringDataIngresoInventarioRepository springDataIngresoInventarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoSpyBean
    private LoteRepositoryAdapter loteRepositoryAdapter;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;
    private String tokenAdmin;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        asegurarRol("ADMINISTRADORA");
        asegurarRol("TRABAJADORA");
        crearUsuarioDirecto("admin.hu06", "Propietaria", "Biofarma", "Admin123*", "ADMINISTRADORA");
        tokenAdmin = obtenerTokenJwt("admin.hu06", "Admin123*");
    }

    @AfterEach
    void tearDown() {
        reset(loteRepositoryAdapter);
    }

    @Test
    void ca01_ca02_deberiaRegistrarIngresoIncrementandoStockSoloConUnidadesEnBuenEstado() throws Exception {
        ProductoEntity producto = crearProducto(10);
        String numeroLote = numeroUnico("LOT-BUENO");

        mockMvc.perform(post("/api/v1/inventario/ingresos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(producto.getIdProducto(), numeroLote, 5, 2, "Faltaron 2 unidades")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoProducto").value(producto.getCodigoProducto()))
                .andExpect(jsonPath("$.numeroLote").value(numeroLote))
                .andExpect(jsonPath("$.cantidadIngresada").value(5))
                .andExpect(jsonPath("$.cantidadFaltante").value(2))
                .andExpect(jsonPath("$.usuarioRegistro").value("admin.hu06"))
                .andExpect(jsonPath("$.stockActualResultante").value(15));

        ProductoEntity actualizado = springDataProductoRepository.findById(producto.getIdProducto()).orElseThrow();
        assertEquals(15, actualizado.getStockActual());

        LoteEntity lote = springDataLoteRepository.findByNumeroLoteIgnoreCase(numeroLote).orElseThrow();
        assertEquals(5, lote.getCantidadInicial());
        assertEquals(5, lote.getCantidadActual());
        assertTrue(springDataIngresoInventarioRepository.count() >= 1);
    }

    @Test
    void ca04_deberiaListarElHistorialConTrazabilidadCompletaOrdenadoDescendente() throws Exception {
        ProductoEntity producto = crearProducto(0);
        String numeroLote = numeroUnico("LOT-HIST");

        mockMvc.perform(post("/api/v1/inventario/ingresos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(producto.getIdProducto(), numeroLote, 8, null, null)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/inventario/ingresos")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numeroLote").value(numeroLote))
                .andExpect(jsonPath("$[0].codigoProducto").value(producto.getCodigoProducto()))
                .andExpect(jsonPath("$[0].nombreMedicamento").value(producto.getNombreComercial()))
                .andExpect(jsonPath("$[0].fechaVencimiento").value("2028-12-31"))
                .andExpect(jsonPath("$[0].usuarioRegistro").value("admin.hu06"))
                .andExpect(jsonPath("$[0].fechaRegistro").exists());
    }

    @Test
    void ca03_deberiaRechazarLoteDeOtroMedicamentoSinAlterarElStock() throws Exception {
        ProductoEntity productoA = crearProducto(10);
        ProductoEntity productoB = crearProducto(10);
        String numeroLoteCompartido = numeroUnico("LOT-CRUZADO");
        crearLoteDirecto(productoB.getIdProducto(), numeroLoteCompartido);

        mockMvc.perform(post("/api/v1/inventario/ingresos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(productoA.getIdProducto(), numeroLoteCompartido, 5, null, null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Lote duplicado"));

        ProductoEntity sinCambios = springDataProductoRepository.findById(productoA.getIdProducto()).orElseThrow();
        assertEquals(10, sinCambios.getStockActual());
    }

    @Test
    void ca05_deberiaRevertirLoteYStockCuandoFallaLaPersistenciaDelIngreso() throws Exception {
        ProductoEntity producto = crearProducto(10);
        String numeroLote = numeroUnico("LOT-ROLLBACK");

        doThrow(new IllegalStateException("Fallo simulado de persistencia"))
                .when(loteRepositoryAdapter).save(any(Lote.class));

        mockMvc.perform(post("/api/v1/inventario/ingresos")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(producto.getIdProducto(), numeroLote, 5, null, null)))
                .andExpect(status().isInternalServerError());

        ProductoEntity sinCambios = springDataProductoRepository.findById(producto.getIdProducto()).orElseThrow();
        assertEquals(10, sinCambios.getStockActual());
        assertTrue(springDataLoteRepository.findByNumeroLoteIgnoreCase(numeroLote).isEmpty());
    }

    private String payload(Integer idProducto, String numeroLote, int cantidad, Integer faltante, String observacion) {
        return """
                {
                  "idProducto": %d,
                  "numeroLote": "%s",
                  "cantidadBuenEstado": %d,
                  "fechaVencimiento": "2028-12-31",
                  "cantidadFaltante": %s,
                  "observacionFaltantes": %s
                }
                """.formatted(
                idProducto,
                numeroLote,
                cantidad,
                faltante == null ? "null" : faltante,
                observacion == null ? "null" : "\"" + observacion + "\""
        );
    }

    private ProductoEntity crearProducto(int stockActual) {
        String sufijo = numeroUnico("MED-HU06");
        ProductoEntity producto = new ProductoEntity();
        producto.setCodigoProducto(sufijo);
        producto.setNombreComercial("Paracetamol " + sufijo);
        producto.setPrincipioActivo("Paracetamol");
        producto.setPresentacion("Caja x 20 tabletas");
        producto.setLaboratorio("Genfar");
        producto.setPrecioVenta(new BigDecimal("12.50"));
        producto.setStockActual(stockActual);
        producto.setStockMinimo(5);
        producto.setRequiereReceta(false);
        producto.setActivo(true);
        producto.setFechaRegistro(LocalDateTime.now());
        return springDataProductoRepository.saveAndFlush(producto);
    }

    private void crearLoteDirecto(Integer idProducto, String numeroLote) {
        LoteEntity lote = new LoteEntity();
        lote.setIdProducto(idProducto);
        lote.setNumeroLote(numeroLote);
        lote.setFechaVencimiento(LocalDate.now().plusMonths(10));
        lote.setCantidadInicial(20);
        lote.setCantidadActual(20);
        lote.setPrecioVenta(new BigDecimal("12.50"));
        lote.setFechaIngreso(LocalDateTime.now());
        springDataLoteRepository.saveAndFlush(lote);
    }

    private String numeroUnico(String prefijo) {
        return prefijo + "-" + SECUENCIA.incrementAndGet() + "-" + System.nanoTime();
    }

    private void asegurarRol(String nombreRol) {
        if (springDataRolRepository.findByNombre(nombreRol).isEmpty()) {
            springDataRolRepository.saveAndFlush(new RolEntity(null, nombreRol));
        }
    }

    private void crearUsuarioDirecto(String codigo, String nombres, String apellidos, String password, String rolNombre) {
        if (springDataUsuarioRepository.findByCodigoUsuarioIgnoreCase(codigo).isPresent()) {
            return;
        }
        RolEntity rol = springDataRolRepository.findByNombre(rolNombre).orElseThrow();
        UsuarioEntity entity = new UsuarioEntity();
        entity.setCodigoUsuario(codigo);
        entity.setNombres(nombres);
        entity.setApellidos(apellidos);
        entity.setPasswordHash(passwordEncoder.encode(password));
        entity.setRol(rol);
        entity.setActivo(true);
        entity.setFechaCreacion(LocalDateTime.now());
        springDataUsuarioRepository.saveAndFlush(entity);
    }

    private String obtenerTokenJwt(String codigoUsuario, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigoUsuario": "%s",
                                  "password": "%s"
                                }
                                """.formatted(codigoUsuario, password)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
