package com.biofarma.inventario.infrastructure.security;

import com.biofarma.inventario.application.service.TokenProvider;
import com.biofarma.inventario.domain.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import javax.crypto.SecretKey;

/**
 * Componente de infraestructura para la generación, firma y validación de tokens JWT
 * utilizando JJWT y clave segura HMAC-SHA256 (HU-02 / HU-03).
 */
public class JwtService implements TokenProvider {

    private static final int MIN_SECRET_KEY_BYTES = 32;
    private static final String CLAIM_ID_USUARIO = "idUsuario";
    private static final String CLAIM_CODIGO_USUARIO = "codigoUsuario";
    private static final String CLAIM_NOMBRES = "nombres";
    private static final String CLAIM_APELLIDOS = "apellidos";
    private static final String CLAIM_ROL = "rol";

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            String secretKeyString,
            long expirationMs
    ) {
        if (secretKeyString == null || secretKeyString.isBlank()
                || secretKeyString.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_KEY_BYTES) {
            throw new IllegalArgumentException(
                    "La clave secreta JWT (JWT_SECRET) es obligatoria y debe tener al menos 32 caracteres (256 bits)."
            );
        }
        this.signingKey = Keys.hmacShaKeyFor(secretKeyString.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    @Override
    public String generarToken(Usuario usuario) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put(CLAIM_ID_USUARIO, usuario.getIdUsuario());
        extraClaims.put(CLAIM_CODIGO_USUARIO, usuario.getCodigoUsuario());
        extraClaims.put(CLAIM_NOMBRES, usuario.getNombres());
        extraClaims.put(CLAIM_APELLIDOS, usuario.getApellidos());
        extraClaims.put(CLAIM_ROL, usuario.getRol().getNombre().name());

        return construirToken(extraClaims, usuario.getCodigoUsuario());
    }

    public String generarToken(Integer idUsuario, String codigoUsuario, String rol) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put(CLAIM_ID_USUARIO, idUsuario);
        extraClaims.put(CLAIM_CODIGO_USUARIO, codigoUsuario);
        extraClaims.put(CLAIM_ROL, rol);

        return construirToken(extraClaims, codigoUsuario);
    }

    @Override
    public long getExpiracionMs() {
        return expirationMs;
    }

    public String extraerCodigoUsuario(String token) {
        return extraerClaims(token).getSubject();
    }

    public String extraerRol(String token) {
        Claims claims = extraerClaims(token);
        return claims.get(CLAIM_ROL, String.class);
    }

    public Date extraerFechaExpiracion(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("El token no puede ser nulo ni vacío.");
        }
        return extraerClaims(token).getExpiration();
    }

    public boolean esTokenValido(String token) {
        return extraerClaimsVigentes(token).isPresent();
    }

    public boolean esTokenValido(String token, String codigoUsuarioEsperado) {
        return extraerClaimsVigentes(token)
                .map(Claims::getSubject)
                .filter(codigoUsuario -> codigoUsuario.equalsIgnoreCase(codigoUsuarioEsperado))
                .isPresent();
    }

    public Claims extraerClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private String construirToken(Map<String, Object> extraClaims, String subject) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claims(extraClaims)
                .subject(subject)
                .issuedAt(new Date(now))
                .expiration(new Date(now + expirationMs))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    private Optional<Claims> extraerClaimsVigentes(String token) {
        try {
            Claims claims = extraerClaims(token);
            Date expiration = claims.getExpiration();
            return expiration != null && expiration.after(new Date())
                    ? Optional.of(claims)
                    : Optional.empty();
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
