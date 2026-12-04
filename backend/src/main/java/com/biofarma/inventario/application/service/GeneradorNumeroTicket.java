package com.biofarma.inventario.application.service;

import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Componente dedicado a la generación de números únicos de ticket de venta (SRP).
 * Aísla el detalle técnico de codificación UUID/Base64 del coordinador transaccional de ventas.
 */
@Component
public class GeneradorNumeroTicket {

    private static final String PREFIJO_NUMERO_TICKET = "V-";
    private static final int BYTES_UUID = 16;

    public String generar() {
        UUID uuid = UUID.randomUUID();
        byte[] bytes = ByteBuffer.allocate(BYTES_UUID)
                .putLong(uuid.getMostSignificantBits())
                .putLong(uuid.getLeastSignificantBits())
                .array();
        return PREFIJO_NUMERO_TICKET + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
