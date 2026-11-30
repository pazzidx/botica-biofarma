package com.biofarma.inventario.integration;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.biofarma.inventario.infrastructure.persistence.entity.DetalleVentaEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.ProductoEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.RolEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.UsuarioEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.VentaEntity;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataProductoRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataRolRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataUsuarioRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataVentaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * Pruebas de integración HU-12 cubriendo CA-01 a CA-05 con seguridad JWT y persistencia JPA.
 */
@SpringBootTest
@Transactional
class ReporteDiarioIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private SpringDataRolRepository springDataRolRepository;

    @Autowired
    private SpringDataUsuarioRepository springDataUsuarioRepository;

    @Autowired
    private SpringDataProductoRepository springDataProductoRepository;

    @Autowired
    private SpringDataVentaRepository springDataVentaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    private String tokenAdmin;
    private String tokenTrabajadora;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        asegurarRol("ADMINISTRADORA");
        asegurarRol("TRABAJADORA");

        UsuarioEntity admin = crearUsuario("admin.hu12", "Propietaria", "Biofarma", "Admin123*", "ADMINISTRADORA");
        UsuarioEntity trabA = crearUsuario("trab01.hu12", "Lucia", "Gomez", "Clave123*", "TRABAJADORA");
        UsuarioEntity trabB = crearUsuario("trab02.hu12", "Rosa", "Paredes", "Clave123*", "TRABAJADORA");

        tokenAdmin = obtenerTokenJwt(admin.getCodigoUsuario(), "Admin123*");
        tokenTrabajadora = obtenerTokenJwt(trabA.getCodigoUsuario(), "Clave123*");

        crearProducto("HU12-MED-01", "Paracetamol 500mg", "Caja x 20", new BigDecimal("12.50"), 25, 10, true);
        crearProducto("HU12-MED-02", "Ibuprofeno 400mg", "Caja x 10", new BigDecimal("8.00"), 4, 5, true);
        crearProducto("HU12-MED-03", "Amoxicilina 500mg", "Caja x 12", new BigDecimal("16.00"), 0, 5, true);
        crearProducto("HU12-MED-INACTIVO", "Producto Inactivo", "Blister", new BigDecimal("5.00"), 10, 5, false);

        // Ventas dentro de la fecha objetivo: 2026-11-15 (desde 00:00:00 hasta 23:59:59.999)
        crearVenta("T-HU12-01", trabA, LocalDateTime.of(2026, 11, 15, 0, 0, 0),
                "Paracetamol 500mg", 2, new BigDecimal("12.50"));
        crearVenta("T-HU12-02", trabB, LocalDateTime.of(2026, 11, 15, 23, 59, 59, 999_000_000),
                "Amoxicilina 500mg", 3, new BigDecimal("16.00"));

        // Ventas fuera de la fecha objetivo (día anterior y día siguiente)
        crearVenta("T-HU12-PREV", trabA, LocalDateTime.of(2026, 11, 14, 23, 59, 59, 999_000_000),
                "Paracetamol 500mg", 5, new BigDecimal("12.50"));
        crearVenta("T-HU12-NEXT", trabB, LocalDateTime.of(2026, 11, 16, 0, 0, 0),
                "Ibuprofeno 400mg", 4, new BigDecimal("8.00"));
    }

    @Test
    void deberiaGenerarReporteDiarioConsolidadoParaAdministradora() throws Exception {
        mockMvc.perform(get("/api/v1/reportes/diario")
                        .param("fecha", "2026-11-15")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaConsultada").value("2026-11-15"))
                .andExpect(jsonPath("$.totalVendidoSoles").value(73.00))
                .andExpect(jsonPath("$.totalUnidadesVendidas").value(5))
                .andExpect(jsonPath("$.cantidadVentas").value(2))
                .andExpect(jsonPath("$.desgloseTrabajadoras", hasSize(2)))
                .andExpect(jsonPath("$.desgloseTrabajadoras[0].codigoUsuario").value("trab02.hu12"))
                .andExpect(jsonPath("$.desgloseTrabajadoras[0].montoRecaudadoSoles").value(48.00))
                .andExpect(jsonPath("$.desgloseTrabajadoras[1].codigoUsuario").value("trab01.hu12"))
                .andExpect(jsonPath("$.desgloseTrabajadoras[1].montoRecaudadoSoles").value(25.00))
                .andExpect(jsonPath("$.inventarioCierre[*].codigo", hasItem("HU12-MED-01")))
                .andExpect(jsonPath("$.inventarioCierre[*].codigo", hasItem("HU12-MED-02")))
                .andExpect(jsonPath("$.inventarioCierre[*].codigo", hasItem("HU12-MED-03")));
    }

    @Test
    void deberiaRetornarCerosYInventarioCuandoFechaNoTieneVentas() throws Exception {
        mockMvc.perform(get("/api/v1/reportes/diario")
                        .param("fecha", "2026-11-10")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaConsultada").value("2026-11-10"))
                .andExpect(jsonPath("$.totalVendidoSoles").value(0))
                .andExpect(jsonPath("$.totalUnidadesVendidas").value(0))
                .andExpect(jsonPath("$.cantidadVentas").value(0))
                .andExpect(jsonPath("$.desgloseTrabajadoras", hasSize(0)))
                .andExpect(jsonPath("$.inventarioCierre[*].codigo", hasItem("HU12-MED-01")));
    }

    @Test
    void deberiaRetornar400ParaFechaInvalida() throws Exception {
        mockMvc.perform(get("/api/v1/reportes/diario")
                        .param("fecha", "2026-02-30")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void deberiaRetornar403CuandoTrabajadoraConsultaReporteDiario() throws Exception {
        mockMvc.perform(get("/api/v1/reportes/diario")
                        .param("fecha", "2026-11-15")
                        .header("Authorization", "Bearer " + tokenTrabajadora))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void deberiaRetornar401SinToken() throws Exception {
        mockMvc.perform(get("/api/v1/reportes/diario")
                        .param("fecha", "2026-11-15"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    private void asegurarRol(String nombreRol) {
        if (springDataRolRepository.findByNombre(nombreRol).isEmpty()) {
            springDataRolRepository.saveAndFlush(new RolEntity(null, nombreRol));
        }
    }

    private UsuarioEntity crearUsuario(String codigo, String nombres, String apellidos, String password, String rolNombre) {
        return springDataUsuarioRepository.findByCodigoUsuarioIgnoreCase(codigo).orElseGet(() -> {
            RolEntity rol = springDataRolRepository.findByNombre(rolNombre).orElseThrow();
            UsuarioEntity entity = new UsuarioEntity();
            entity.setCodigoUsuario(codigo);
            entity.setNombres(nombres);
            entity.setApellidos(apellidos);
            entity.setPasswordHash(passwordEncoder.encode(password));
            entity.setRol(rol);
            entity.setActivo(true);
            entity.setFechaCreacion(LocalDateTime.now());
            return springDataUsuarioRepository.saveAndFlush(entity);
        });
    }

    private void crearProducto(
            String codigo,
            String nombre,
            String presentacion,
            BigDecimal precio,
            int stockActual,
            int stockMinimo,
            boolean activo
    ) {
        ProductoEntity entity = new ProductoEntity();
        entity.setCodigoProducto(codigo);
        entity.setNombreComercial(nombre);
        entity.setPrincipioActivo(nombre);
        entity.setPresentacion(presentacion);
        entity.setLaboratorio("Lab Demo");
        entity.setPrecioVenta(precio);
        entity.setStockActual(stockActual);
        entity.setStockMinimo(stockMinimo);
        entity.setRequiereReceta(false);
        entity.setActivo(activo);
        entity.setFechaRegistro(LocalDateTime.now());
        springDataProductoRepository.saveAndFlush(entity);
    }

    private void crearVenta(
            String ticket,
            UsuarioEntity usuario,
            LocalDateTime fecha,
            String nombreProducto,
            int cantidad,
            BigDecimal precioUnitario
    ) {
        BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(cantidad));
        VentaEntity venta = new VentaEntity();
        venta.setNumeroTicket(ticket);
        venta.setUsuario(usuario);
        venta.setFechaVenta(fecha);
        venta.setTotal(subtotal);
        venta.setEstado("COMPLETADA");

        DetalleVentaEntity detalle = new DetalleVentaEntity();
        detalle.setIdLote(1);
        detalle.setNombreProducto(nombreProducto);
        detalle.setNumeroLote("LOT-HU12");
        detalle.setCantidad(cantidad);
        detalle.setPrecioUnitario(precioUnitario);
        detalle.setSubtotal(subtotal);

        venta.agregarDetalle(detalle);
        springDataVentaRepository.saveAndFlush(venta);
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
