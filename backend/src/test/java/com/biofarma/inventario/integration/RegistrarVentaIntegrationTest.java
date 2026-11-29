package com.biofarma.inventario.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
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
import com.biofarma.inventario.infrastructure.persistence.repository.VentaRepositoryAdapter;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import jakarta.persistence.EntityManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:hu08_ventas;MODE=MSSQLServer;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class RegistrarVentaIntegrationTest {

    @Autowired private WebApplicationContext context;
    @Autowired private SpringDataProductoRepository productos;
    @Autowired private SpringDataLoteRepository lotes;
    @Autowired private SpringDataVentaRepository ventas;
    @Autowired private SpringDataRolRepository roles;
    @Autowired private SpringDataUsuarioRepository usuarios;
    @Autowired private PasswordEncoder passwords;
    @Autowired private EntityManager entityManager;
    @MockitoSpyBean private VentaRepositoryAdapter persistencia;

    private MockMvc mvc;
    private String token;
    private Integer idUsuario;

    @BeforeEach
    void autenticar() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        token = autenticarComo("TRABAJADORA");
    }

    private String autenticarComo(String nombreRol) throws Exception {
        RolEntity rol = roles.findByNombre(nombreRol)
                .orElseGet(() -> roles.saveAndFlush(new RolEntity(null, nombreRol)));
        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setCodigoUsuario(codigo("U"));
        usuario.setNombres("Rosa");
        usuario.setApellidos("Prueba");
        usuario.setPasswordHash(passwords.encode("PruebaVentas123*"));
        usuario.setActivo(true);
        usuario.setRol(rol);
        usuario.setFechaCreacion(LocalDateTime.now());
        usuarios.saveAndFlush(usuario);
        if ("TRABAJADORA".equals(nombreRol)) {
            idUsuario = usuario.getIdUsuario();
        }
        var respuesta = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigoUsuario":"%s","password":"PruebaVentas123*"}
                                """.formatted(usuario.getCodigoUsuario())))
                .andExpect(status().isOk()).andReturn();
        return new ObjectMapper().readTree(respuesta.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void registraMultiproductoConPreciosDelServidorYDescuentaPorFefo() throws Exception {
        var a = producto("0.10", 11, true);
        var b = producto("2.35", 3, true);
        var posterior = lote(a, 5, 10);
        var primero = lote(a, 2, 3);
        var vencido = lote(a, 4, -1);
        var segundoProducto = lote(b, 3, 7);
        long anteriores = ventas.count();

        registrar(item(b, "2"), item(a, "1"), item(a, "2"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idUsuario").value(idUsuario))
                .andExpect(jsonPath("$.total").value(5.00))
                .andExpect(jsonPath("$.detalles.length()").value(3))
                .andExpect(jsonPath("$.detalles[0].idLote").value(primero.getIdLote()))
                .andExpect(jsonPath("$.detalles[0].subtotal").value(0.20))
                .andExpect(jsonPath("$.detalles[1].subtotal").value(0.10))
                .andExpect(jsonPath("$.detalles[2].subtotal").value(4.70));

        assertEquals(anteriores + 1, ventas.count());
        assertEquals(8, stock(a));
        assertEquals(1, stock(b));
        assertEquals(0, saldo(primero));
        assertEquals(4, saldo(posterior));
        assertEquals(4, saldo(vencido));
        assertEquals(1, saldo(segundoProducto));
    }

    @Test
    void rechazaCantidadInvalidaYMedicamentoInactivo() throws Exception {
        var a = producto("1.00", 5, true);
        var inactivo = producto("1.00", 5, false);
        var lote = lote(a, 5, 4);
        lote(inactivo, 5, 4);
        long anteriores = ventas.count();
        for (String cantidad : List.of("0", "-1", "1.5", "null")) {
            registrar(item(a, cantidad)).andExpect(status().isBadRequest());
        }
        registrar(item(inactivo, "1")).andExpect(status().isBadRequest());
        registrar().andExpect(status().isBadRequest());
        assertEquals(anteriores, ventas.count());
        assertEquals(5, stock(a));
        assertEquals(5, saldo(lote));
    }

    @Test
    void informaStockVendibleYRevierteElDescuentoDelProductoAnterior() throws Exception {
        var a = producto("1.00", 2, true);
        var b = producto("2.00", 8, true);
        var loteA = lote(a, 2, 5);
        var loteB = lote(b, 1, 5);
        lote(b, 7, 0);
        long anteriores = ventas.count();

        mvc.perform(get("/api/v1/ventas/disponibilidad")
                        .header("Authorization", "Bearer " + token)
                        .param("termino", b.getCodigoProducto()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stockActual").value(1));

        registrar(item(a, "1"), item(b, "1"), item(b, "1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.cantidadDisponible").value("1"));

        assertEquals(anteriores, ventas.count());
        assertEquals(2, stock(a));
        assertEquals(2, saldo(loteA));
        assertEquals(8, stock(b));
        assertEquals(1, saldo(loteB));
    }

    @Test
    void revierteCabeceraDetallesYStockSiFallaDespuesDePersistir() throws Exception {
        var a = producto("1.00", 2, true);
        var lote = lote(a, 2, 5);
        long cabeceras = ventas.count();
        long detalles = contarDetalles();
        doAnswer(invocacion -> {
            invocacion.callRealMethod();
            throw new IllegalStateException("Fallo de prueba después de persistir");
        }).when(persistencia).guardar(any());

        registrar(item(a, "1")).andExpect(status().isInternalServerError());

        assertEquals(cabeceras, ventas.count());
        assertEquals(detalles, contarDetalles());
        assertEquals(2, stock(a));
        assertEquals(2, saldo(lote));
    }

    @Test
    void dosConfirmacionesSimultaneasNoSobrevenden() throws Exception {
        var a = producto("1.00", 2, true);
        var lote = lote(a, 2, 5);
        var barrera = new CyclicBarrier(2);
        var executor = Executors.newFixedThreadPool(2);
        long anteriores = ventas.count();
        try {
            var primera = executor.submit(() -> confirmarEnParalelo(a, barrera));
            var segunda = executor.submit(() -> confirmarEnParalelo(a, barrera));
            var estados = List.of(primera.get(20, TimeUnit.SECONDS), segunda.get(20, TimeUnit.SECONDS));
            assertEquals(List.of(201, 409), estados.stream().sorted().toList());
        } finally {
            executor.shutdownNow();
        }
        assertEquals(anteriores + 1, ventas.count());
        assertEquals(0, stock(a));
        assertEquals(0, saldo(lote));
    }

    @Test
    void registraConstanciaDeRecetaEnVentasConProductosReguladosYMixtos() throws Exception {
        var regulado = productoConReceta();
        var libre = producto("1.00", 5, true);
        var loteRegulado = lote(regulado, 5, 5);
        lote(libre, 5, 5);

        mvc.perform(get("/api/v1/ventas/disponibilidad")
                        .header("Authorization", "Bearer " + token)
                        .param("termino", regulado.getCodigoProducto()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].requiereReceta").value(true));

        String constancia = """
                ,"codigoReceta":" RX-17 ","observacionReceta":" Original físico retenido "
                """;
        registrarConConstancia(constancia, item(regulado, "1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoReceta").value("RX-17"));

        var respuesta = registrarConConstancia(constancia, item(libre, "1"), item(regulado, "1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.detalles.length()").value(2))
                .andReturn();
        int idVenta = new ObjectMapper().readTree(respuesta.getResponse().getContentAsString())
                .get("idVenta").asInt();
        String tokenAdmin = autenticarComo("ADMINISTRADORA");

        mvc.perform(get("/api/v1/ventas/{id}", idVenta)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoReceta").value("RX-17"))
                .andExpect(jsonPath("$.observacionReceta").value("Original físico retenido"));
        assertEquals(3, stock(regulado));
        assertEquals(3, saldo(loteRegulado));
    }

    @Test
    void rechazaConstanciaIncompletaSinPersistirNiDescontarInventario() throws Exception {
        var libre = producto("1.00", 5, true);
        var regulado = productoConReceta();
        var loteLibre = lote(libre, 5, 5);
        var loteRegulado = lote(regulado, 5, 5);
        long cabeceras = ventas.count();
        long detalles = contarDetalles();

        for (String constancia : List.of(
                "",
                ",\"codigoReceta\":null,\"observacionReceta\":null",
                ",\"codigoReceta\":\"\",\"observacionReceta\":\"Original\"",
                ",\"codigoReceta\":\"RX-17\",\"observacionReceta\":\"\"",
                ",\"codigoReceta\":\"   \",\"observacionReceta\":\"Original\"",
                ",\"codigoReceta\":\"RX-17\",\"observacionReceta\":\"   \"")) {
            registrarConConstancia(constancia, item(libre, "1"), item(regulado, "1"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(
                            "Complete el código o número de receta y la observación de la constancia."));
        }

        registrarConConstancia(",\"codigoReceta\":\"" + "R".repeat(51) + "\",\"observacionReceta\":\"Original\"",
                item(regulado, "1")).andExpect(status().isBadRequest());
        registrarConConstancia(",\"codigoReceta\":\"RX-17\",\"observacionReceta\":\"" + "O".repeat(256) + "\"",
                item(regulado, "1")).andExpect(status().isBadRequest());

        assertEquals(cabeceras, ventas.count());
        assertEquals(detalles, contarDetalles());
        assertEquals(5, stock(libre));
        assertEquals(5, stock(regulado));
        assertEquals(5, saldo(loteLibre));
        assertEquals(5, saldo(loteRegulado));
    }

    private ProductoEntity productoConReceta() {
        var producto = producto("2.00", 5, true);
        producto.setRequiereReceta(true);
        return productos.saveAndFlush(producto);
    }

    private Integer confirmarEnParalelo(ProductoEntity producto, CyclicBarrier barrera) throws Exception {
        barrera.await(5, TimeUnit.SECONDS);
        return registrar(item(producto, "2")).andReturn().getResponse().getStatus();
    }

    private ResultActions registrar(String... items) throws Exception {
        return registrarConConstancia("", items);
    }

    private ResultActions registrarConConstancia(String constancia, String... items) throws Exception {
        return mvc.perform(post("/api/v1/ventas").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idUsuario\":-1,\"items\":[" + String.join(",", items) + "]" + constancia + "}"));
    }

    private String item(ProductoEntity producto, String cantidad) {
        return """
                {"idProducto":%d,"cantidad":%s,"precioUnitario":999.99}
                """.formatted(producto.getIdProducto(), cantidad);
    }

    private ProductoEntity producto(String precio, int stock, boolean activo) {
        ProductoEntity producto = new ProductoEntity();
        producto.setCodigoProducto(codigo("P"));
        producto.setNombreComercial(producto.getCodigoProducto());
        producto.setPrincipioActivo("Paracetamol");
        producto.setPresentacion("Caja");
        producto.setLaboratorio("Prueba");
        producto.setPrecioVenta(new BigDecimal(precio));
        producto.setStockActual(stock);
        producto.setActivo(activo);
        producto.setFechaRegistro(LocalDateTime.now());
        return productos.saveAndFlush(producto);
    }

    private LoteEntity lote(ProductoEntity producto, int stock, int diasHastaVencer) {
        LoteEntity lote = new LoteEntity();
        lote.setIdProducto(producto.getIdProducto());
        lote.setNumeroLote(codigo("L"));
        lote.setFechaVencimiento(LocalDate.now(ZoneId.of("America/Lima")).plusDays(diasHastaVencer));
        lote.setCantidadInicial(stock);
        lote.setCantidadActual(stock);
        lote.setPrecioVenta(new BigDecimal("9.99"));
        lote.setFechaIngreso(LocalDateTime.now());
        return lotes.saveAndFlush(lote);
    }

    private long contarDetalles() {
        return entityManager.createQuery("SELECT COUNT(d) FROM DetalleVentaEntity d", Long.class)
                .getSingleResult();
    }

    private int stock(ProductoEntity producto) {
        return productos.findById(producto.getIdProducto()).orElseThrow().getStockActual();
    }

    private int saldo(LoteEntity lote) {
        return lotes.findById(lote.getIdLote()).orElseThrow().getCantidadActual();
    }

    private String codigo(String prefijo) {
        return prefijo + UUID.randomUUID().toString().substring(0, 12);
    }
}
