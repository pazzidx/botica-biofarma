package com.biofarma.inventario.infrastructure.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de OpenAPI / Swagger UI con soporte de autenticación Bearer JWT.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "API REST - Botica Biofarma",
                version = "1.0.0",
                description = "Documentación interactiva de los servicios REST para gestión de inventario, lotes, ventas POS y reportes de la Botica Biofarma (IS-388)."
        ),
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class OpenApiConfig {
}
