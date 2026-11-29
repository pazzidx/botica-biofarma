package com.biofarma.inventario.integration;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.biofarma.inventario.infrastructure.persistence.entity.LoteEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.ProductoEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.RolEntity;
import com.biofarma.inventario.infrastructure.persistence.entity.UsuarioEntity;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataLoteRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataProductoRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataRolRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataUsuarioRepository;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataVentaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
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
 * Pruebas de integración HU-09 cubriendo CA-01, CA-02, CA-04 y CA-05 con JWT real.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:hu09_tickets;MODE=MSSQLServer;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
@Transactional
class TicketVentaIntegrationTest {

    @Autowired private WebApplicationContext context;
    @Autowired private SpringDataRolRepository roles;
    @Autowired private SpringDataUsuarioRepository usuarios;
    @Autowired private SpringDataProductoRepository productos;
    @Autowired private SpringDataLoteRepository lotes;
    @Autowired private SpringDataVentaRepository ventas;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private EntityManager entityManager;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    private String tokenAdmin;
    private String tokenTrabA;
    private String tokenTrabB;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        asegurarRol("ADMINISTRADORA");
        asegurarRol("TRABAJADORA");

        crearUsuarioDirecto("admin.hu09", "Propietaria", "Biofarma", "Admin123*", "ADMINISTRADORA");
        crearUsuarioViaApi("trab01.hu09", "Lucia", "Gomez", "Clave123*", "TRABAJADORA");
        crearUsuarioViaApi("trab02.hu09", "Rosa", "Paredes", "Clave123*", "TRABAJADORA");

        tokenAdmin = obtenerTokenJwt("admin.hu09", "Admin123*");
        tokenTrabA = obtenerTokenJwt("trab01.hu09", "Clave123*");
        tokenTrabB = obtenerTokenJwt("trab02.hu09", "Clave123*");
    }

    @Test
    void ca01_ca02_registraVentaYGeneraTicketConDatosExactos() throws Exception {
        ProductoEntity paracetamol = crearProducto("Paracetamol 500mg", "7.50", 10);
        LoteEntity loteParacetamol = crearLote(paracetamol, 10, 60);
        ProductoEntity ibuprofeno = crearProducto("Ibuprofeno 400mg", "12.00", 5);
        LoteEntity loteIbuprofeno = crearLote(ibuprofeno, 5, 90);

        MvcResult registro = mockMvc.perform(post("/api/v1/ventas")
                        .header("Authorization", "Bearer " + tokenTrabA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "items": [
                                    {"idProducto": %d, "cantidad": 2},
                                    {"idProducto": %d, "cantidad": 1}
                                  ]
                                }
                                """.formatted(paracetamol.getIdProducto(), ibuprofeno.getIdProducto())))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode ventaJson = objectMapper.readTree(registro.getResponse().getContentAsString());
        int idVenta = ventaJson.get("idVenta").asInt();
        String numeroTicket = ventaJson.get("numeroTicket").asText();

        mockMvc.perform(get("/api/ventas/" + idVenta + "/ticket")
                        .header("Authorization", "Bearer " + tokenTrabA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idVenta").value(idVenta))
                .andExpect(jsonPath("$.encabezado").value("Botica Biofarma"))
                .andExpect(jsonPath("$.tipoComprobante").value("TICKET INTERNO DE VENTA"))
                .andExpect(jsonPath("$.numeroOperacion").value(String.format("OP-%06d", idVenta)))
                .andExpect(jsonPath("$.numeroTicket").value(numeroTicket))
                .andExpect(jsonPath("$.trabajadoraResponsable").value("Lucia Gomez"))
                .andExpect(jsonPath("$.codigoTrabajadora").value("trab01.hu09"))
                .andExpect(jsonPath("$.simboloMoneda").value("S/"))
                .andExpect(jsonPath("$.totalUnidades").value(3))
                .andExpect(jsonPath("$.total").value(27.00))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].nombreProducto").value("Paracetamol 500mg"))
                .andExpect(jsonPath("$.items[0].numeroLote").value(loteParacetamol.getNumeroLote()))
                .andExpect(jsonPath("$.items[0].cantidad").value(2))
                .andExpect(jsonPath("$.items[0].precioUnitario").value(7.50))
                .andExpect(jsonPath("$.items[0].subtotal").value(15.00))
                .andExpect(jsonPath("$.items[1].nombreProducto").value("Ibuprofeno 400mg"))
                .andExpect(jsonPath("$.items[1].numeroLote").value(loteIbuprofeno.getNumeroLote()))
                .andExpect(jsonPath("$.items[1].cantidad").value(1))
                .andExpect(jsonPath("$.items[1].precioUnitario").value(12.00))
                .andExpect(jsonPath("$.items[1].subtotal").value(12.00));
    }

    @Test
    void ca04_consultarYReimprimirTicketNoDuplicaVentaNiModificaStock() throws Exception {
        ProductoEntity amoxicilina = crearProducto("Amoxicilina 500mg", "16.00", 8);
        LoteEntity lote = crearLote(amoxicilina, 8, 45);

        MvcResult registro = mockMvc.perform(post("/api/v1/ventas")
                        .header("Authorization", "Bearer " + tokenTrabA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"items":[{"idProducto":%d,"cantidad":3}]}
                                """.formatted(amoxicilina.getIdProducto())))
                .andExpect(status().isCreated())
                .andReturn();

        int idVenta = objectMapper.readTree(registro.getResponse().getContentAsString()).get("idVenta").asInt();
        long ventasDespuesDeRegistrar = ventas.count();
        long detallesDespuesDeRegistrar = contarDetalles();

        assertEquals(5, productos.findById(amoxicilina.getIdProducto()).orElseThrow().getStockActual());
        assertEquals(5, lotes.findById(lote.getIdLote()).orElseThrow().getCantidadActual());

        // Primera consulta y reimpresión en ambas rutas soportadas
        String respuesta1 = mockMvc.perform(get("/api/ventas/" + idVenta + "/ticket")
                        .header("Authorization", "Bearer " + tokenTrabA))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String respuesta2 = mockMvc.perform(get("/api/v1/ventas/" + idVenta + "/ticket")
                        .header("Authorization", "Bearer " + tokenTrabA))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertEquals(respuesta1, respuesta2);
        assertEquals(ventasDespuesDeRegistrar, ventas.count());
        assertEquals(detallesDespuesDeRegistrar, contarDetalles());
        assertEquals(5, productos.findById(amoxicilina.getIdProducto()).orElseThrow().getStockActual());
        assertEquals(5, lotes.findById(lote.getIdLote()).orElseThrow().getCantidadActual());
    }

    @Test
    void ca05_trabajadoraNoPuedeConsultarTicketDeOtraTrabajadoraYAdminSiPuede() throws Exception {
        ProductoEntity producto = crearProducto("Naproxeno 550mg", "5.00", 10);
        crearLote(producto, 10, 120);

        MvcResult registroTrabB = mockMvc.perform(post("/api/v1/ventas")
                        .header("Authorization", "Bearer " + tokenTrabB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"items":[{"idProducto":%d,"cantidad":2}]}
                                """.formatted(producto.getIdProducto())))
                .andExpect(status().isCreated())
                .andReturn();

        int idVentaTrabB = objectMapper.readTree(registroTrabB.getResponse().getContentAsString()).get("idVenta").asInt();

        // Trabajadora A intenta consultar ticket de Trabajadora B -> HTTP 403 Forbidden
        mockMvc.perform(get("/api/ventas/" + idVentaTrabB + "/ticket")
                        .header("Authorization", "Bearer " + tokenTrabA))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Trabajadora B puede consultar su propio ticket -> HTTP 200 OK
        mockMvc.perform(get("/api/ventas/" + idVentaTrabB + "/ticket")
                        .header("Authorization", "Bearer " + tokenTrabB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoTrabajadora").value("trab02.hu09"));

        // Administradora puede consultar cualquier ticket -> HTTP 200 OK
        mockMvc.perform(get("/api/ventas/" + idVentaTrabB + "/ticket")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trabajadoraResponsable").value("Rosa Paredes"));
    }

    private void asegurarRol(String nombreRol) {
        if (roles.findByNombre(nombreRol).isEmpty()) {
            roles.saveAndFlush(new RolEntity(null, nombreRol));
        }
    }

    private void crearUsuarioDirecto(String codigo, String nombres, String apellidos, String password, String rolNombre) {
        if (usuarios.findByCodigoUsuarioIgnoreCase(codigo).isPresent()) {
            return;
        }
        RolEntity rol = roles.findByNombre(rolNombre).orElseThrow();
        UsuarioEntity entity = new UsuarioEntity();
        entity.setCodigoUsuario(codigo);
        entity.setNombres(nombres);
        entity.setApellidos(apellidos);
        entity.setPasswordHash(passwordEncoder.encode(password));
        entity.setRol(rol);
        entity.setActivo(true);
        entity.setFechaCreacion(LocalDateTime.now());
        usuarios.saveAndFlush(entity);
    }

    private void crearUsuarioViaApi(String codigo, String nombres, String apellidos, String password, String rol)
            throws Exception {
        mockMvc.perform(post("/api/v1/usuarios")
                        .with(user("setupAdmin").roles("ADMINISTRADORA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigoUsuario": "%s",
                                  "nombres": "%s",
                                  "apellidos": "%s",
                                  "password": "%s",
                                  "rol": "%s"
                                }
                                """.formatted(codigo, nombres, apellidos, password, rol)))
                .andExpect(status().isCreated());
    }

    private String obtenerTokenJwt(String codigoUsuario, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigoUsuario":"%s","password":"%s"}
                                """.formatted(codigoUsuario, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private ProductoEntity crearProducto(String nombre, String precio, int stock) {
        ProductoEntity producto = new ProductoEntity();
        producto.setCodigoProducto("P-" + UUID.randomUUID().toString().substring(0, 8));
        producto.setNombreComercial(nombre);
        producto.setPrincipioActivo("Compuesto");
        producto.setPresentacion("Caja x 10");
        producto.setLaboratorio("Biofarma Lab");
        producto.setPrecioVenta(new BigDecimal(precio));
        producto.setStockActual(stock);
        producto.setActivo(true);
        producto.setFechaRegistro(LocalDateTime.now());
        return productos.saveAndFlush(producto);
    }

    private LoteEntity crearLote(ProductoEntity producto, int stock, int diasParaVencer) {
        LoteEntity lote = new LoteEntity();
        lote.setIdProducto(producto.getIdProducto());
        lote.setNumeroLote("LOT-" + UUID.randomUUID().toString().substring(0, 6));
        lote.setFechaVencimiento(LocalDate.now(ZoneId.of("America/Lima")).plusDays(diasParaVencer));
        lote.setCantidadInicial(stock);
        lote.setCantidadActual(stock);
        lote.setPrecioVenta(producto.getPrecioVenta());
        lote.setFechaIngreso(LocalDateTime.now());
        return lotes.saveAndFlush(lote);
    }

    private long contarDetalles() {
        return entityManager.createQuery("SELECT COUNT(d) FROM DetalleVentaEntity d", Long.class)
                .getSingleResult();
    }
}
