package com.biofarma.inventario.integration;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Pruebas de integración TDD para HU-11: Trazabilidad automática de responsable por venta,
 * prevención de suplantación, filtro administrativo y conservación histórica tras desactivación.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:hu11_trazabilidad;MODE=MSSQLServer;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class TrazabilidadVentaHu11IntegrationTest {

    @Autowired private WebApplicationContext context;
    @Autowired private SpringDataRolRepository roles;
    @Autowired private SpringDataUsuarioRepository usuarios;
    @Autowired private SpringDataProductoRepository productos;
    @Autowired private SpringDataLoteRepository lotes;
    @Autowired private PasswordEncoder passwords;

    private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    private Integer idAdmin;
    private Integer idTrab1;
    private Integer idTrab2;
    private String tokenAdmin;
    private String tokenTrab1;
    private String tokenTrab2;
    private String codigoTrab1;
    private Integer idProducto;

    @BeforeEach
    void prepararEscenario() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        RolEntity rolAdmin = roles.findByNombre("ADMINISTRADORA")
                .orElseGet(() -> roles.saveAndFlush(new RolEntity(null, "ADMINISTRADORA")));
        RolEntity rolTrab = roles.findByNombre("TRABAJADORA")
                .orElseGet(() -> roles.saveAndFlush(new RolEntity(null, "TRABAJADORA")));

        UsuarioEntity admin = crearUsuario("ADM-" + sufijo(), "Elena", "Vargas", rolAdmin);
        UsuarioEntity trab1 = crearUsuario("TR1-" + sufijo(), "Lucia", "Gomez", rolTrab);
        UsuarioEntity trab2 = crearUsuario("TR2-" + sufijo(), "Rosa", "Paredes", rolTrab);

        idAdmin = admin.getIdUsuario();
        idTrab1 = trab1.getIdUsuario();
        idTrab2 = trab2.getIdUsuario();
        codigoTrab1 = trab1.getCodigoUsuario();

        tokenAdmin = login(admin.getCodigoUsuario());
        tokenTrab1 = login(trab1.getCodigoUsuario());
        tokenTrab2 = login(trab2.getCodigoUsuario());

        ProductoEntity producto = new ProductoEntity();
        producto.setCodigoProducto("MED-" + sufijo());
        producto.setNombreComercial("Paracetamol 500mg");
        producto.setPrincipioActivo("Paracetamol");
        producto.setPresentacion("Caja x 20");
        producto.setLaboratorio("Genfar");
        producto.setPrecioVenta(new BigDecimal("10.00"));
        producto.setStockActual(50);
        producto.setStockMinimo(5);
        producto.setRequiereReceta(false);
        producto.setActivo(true);
        producto.setFechaRegistro(LocalDateTime.now());
        idProducto = productos.saveAndFlush(producto).getIdProducto();

        LoteEntity lote = new LoteEntity();
        lote.setIdProducto(idProducto);
        lote.setNumeroLote("LOT-" + sufijo());
        lote.setFechaVencimiento(LocalDate.now().plusMonths(6));
        lote.setCantidadInicial(50);
        lote.setCantidadActual(50);
        lote.setPrecioVenta(new BigDecimal("10.00"));
        lote.setFechaIngreso(LocalDateTime.now());
        lotes.saveAndFlush(lote);
    }

    @Test
    void deberiaAsignarResponsableDesdeJwtIgnorandoSuplantacionYConservarTrasDesactivacion() throws Exception {
        // CA-01 y CA-02: intenta suplantar idUsuario y codigoUsuario en el payload
        String payloadConSuplantacion = """
                {
                  "idUsuario": %d,
                  "codigoUsuario": "suplantado",
                  "items": [{"idProducto": %d, "cantidad": 2}]
                }
                """.formatted(idAdmin, idProducto);

        String ventaBody = mvc.perform(post("/api/v1/ventas")
                        .header("Authorization", "Bearer " + tokenTrab1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadConSuplantacion))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idUsuario").value(idTrab1))
                .andExpect(jsonPath("$.codigoUsuario").value(codigoTrab1))
                .andReturn().getResponse().getContentAsString();

        Integer idVentaTrab1 = json.readTree(ventaBody).get("idVenta").asInt();

        // Venta de trab2 para probar filtro administrativo
        mvc.perform(post("/api/v1/ventas")
                        .header("Authorization", "Bearer " + tokenTrab2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"items":[{"idProducto":%d,"cantidad":1}]}
                                """.formatted(idProducto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idUsuario").value(idTrab2));

        // CA-03: administradora filtra por trab1
        mvc.perform(get("/api/v1/ventas/historial")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .param("idUsuario", String.valueOf(idTrab1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[*].idUsuario", everyItem(is(idTrab1))));

        // Trabajadora2 intenta manipular ?idUsuario=idTrab1 -> servidor lo ignora
        mvc.perform(get("/api/v1/ventas/historial")
                        .header("Authorization", "Bearer " + tokenTrab2)
                        .param("idUsuario", String.valueOf(idTrab1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[*].idUsuario", everyItem(is(idTrab2))));

        // CA-04: desactivar a trab1 no borra la trazabilidad histórica
        UsuarioEntity trab1Desactivada = usuarios.findById(idTrab1).orElseThrow();
        trab1Desactivada.setActivo(false);
        usuarios.saveAndFlush(trab1Desactivada);

        mvc.perform(get("/api/v1/ventas/" + idVentaTrab1)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUsuario").value(idTrab1))
                .andExpect(jsonPath("$.codigoUsuario").value(codigoTrab1))
                .andExpect(jsonPath("$.nombreUsuario").value("Lucia Gomez"));
    }

    private UsuarioEntity crearUsuario(String codigo, String nombres, String apellidos, RolEntity rol) {
        UsuarioEntity u = new UsuarioEntity();
        u.setCodigoUsuario(codigo);
        u.setNombres(nombres);
        u.setApellidos(apellidos);
        u.setPasswordHash(passwords.encode("Clave123*"));
        u.setActivo(true);
        u.setRol(rol);
        u.setFechaCreacion(LocalDateTime.now());
        return usuarios.saveAndFlush(u);
    }

    private String login(String codigo) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigoUsuario":"%s","password":"Clave123*"}
                                """.formatted(codigo)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }

    private String sufijo() {
        return UUID.randomUUID().toString().substring(0, 6);
    }
}
