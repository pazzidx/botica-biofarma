package com.biofarma.inventario.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.biofarma.inventario.application.service.TokenProvider;
import com.biofarma.inventario.domain.model.Rol;
import com.biofarma.inventario.domain.model.RolNombre;
import com.biofarma.inventario.domain.model.Usuario;
import com.biofarma.inventario.domain.repository.StockComandoRepository;
import com.biofarma.inventario.domain.repository.StockConsultaRepository;
import com.biofarma.inventario.domain.service.PasswordHasher;
import com.biofarma.inventario.infrastructure.persistence.repository.ProductoStockInventarioAdapter;
import com.biofarma.inventario.infrastructure.persistence.repository.SpringDataProductoRepository;
import com.biofarma.inventario.infrastructure.security.BCryptPasswordHasherAdapter;
import com.biofarma.inventario.infrastructure.security.JwtService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Pruebas de contrato LSP (Sustitución de Liskov - Fase 4) sobre las implementaciones
 * de infraestructura frente a las interfaces de dominio y aplicación que implementan.
 */
class LspContratosInfraestructuraTest {

    @Test
    void bcryptPasswordHasherCumpleContratoDePasswordHasher() {
        PasswordHasher hasher = new BCryptPasswordHasherAdapter(new BCryptPasswordEncoder());

        String hash = hasher.hash("ClaveSegura2026");

        assertNotEquals("ClaveSegura2026", hash);
        assertTrue(hasher.matches("ClaveSegura2026", hash));
        assertFalse(hasher.matches("OtraClave", hash));
        assertFalse(hasher.matches(null, hash));
        assertFalse(hasher.matches("ClaveSegura2026", null));
        assertFalse(hasher.matches("ClaveSegura2026", "   "));
    }

    @Test
    void jwtServiceCumpleContratoDeTokenProvider() {
        TokenProvider provider = new JwtService(
                "Biofarma2026ClaveSecretaSuperSeguraParaTokensJWT256Bits!",
                28800000L
        );
        Usuario usuario = Usuario.reconstruir(
                1, "admin", "Propietaria", "Biofarma", "$2a$10$hash",
                new Rol(1, RolNombre.ADMINISTRADORA), true, LocalDateTime.of(2026, 1, 1, 0, 0)
        );

        String token = provider.generarToken(usuario);

        assertFalse(token.isBlank());
        assertEquals(28800000L, provider.getExpiracionMs());
    }

    @Test
    void productoStockInventarioAdapterCumpleContratosDeConsultaYComandoAnteEntradasVaciasOInvalidas() {
        SpringDataProductoRepository springRepo = mock(SpringDataProductoRepository.class);
        ProductoStockInventarioAdapter adapter = new ProductoStockInventarioAdapter(springRepo);
        StockConsultaRepository consulta = adapter;
        StockComandoRepository comando = adapter;

        assertEquals(Map.of(), consulta.obtenerStockActualPorProductos(null));
        assertEquals(Map.of(), consulta.obtenerStockActualPorProductos(List.of()));
        assertEquals(0, consulta.obtenerStockActual(null));

        assertEquals(0, comando.incrementarStock(null, 5));
        assertEquals(0, comando.incrementarStock(1, 0));
        assertEquals(0, comando.incrementarStock(1, -3));
        assertEquals(0, comando.decrementarStock(null, 5));
        assertEquals(0, comando.decrementarStock(1, 0));
        assertEquals(0, comando.decrementarStock(1, -2));

        verifyNoInteractions(springRepo);
    }
}
