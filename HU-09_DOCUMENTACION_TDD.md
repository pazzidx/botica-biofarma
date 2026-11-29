# HU-09: Documentación de implementación guiada por pruebas (TDD)
## Ticket interno e impresión térmica — Botica Biofarma

## 1. Objetivo y alcance

HU-09 emite una representación de solo lectura de una venta ya confirmada. El ticket conserva los datos persistidos de venta y detalle: número de operación, número de ticket, fecha y hora, responsable, lotes, cantidades, precios unitarios, subtotales y total en soles. Su consulta o reimpresión no crea ventas ni modifica existencias.

La implementación cubre los criterios CA-01 a CA-05 y las subtareas ST-09.1 a ST-09.4:

| Subtarea | Entregable |
| :--- | :--- |
| ST-09.1 | Consulta REST del ticket persistido, con autorización por propiedad. |
| ST-09.2 | Vista digital ajustable a 58 mm y 80 mm, con reglas de impresión térmica. |
| ST-09.3 | Presentación tras confirmar una venta y consulta/reimpresión desde historial. |
| ST-09.4 | Tests unitarios e integración para exactitud, permisos y ausencia de efectos en ventas e inventario. |

## 2. Ciclos TDD ejecutados

### 2.1 Fase RED

Antes de añadir la implementación, la suite no compilaba porque las pruebas HU-09 ya presentes referenciaban `TicketVentaResponse`, `TicketItemResponse` y `ObtenerTicketVentaUseCase`, aún inexistentes. Al incorporar esos contratos, el siguiente ciclo reveló que `VentaTest` también esperaba los comportamientos de dominio para el correlativo y el nombre visible del responsable. Esos errores de compilación sirvieron como evidencia RED para completar los contratos sin reemplazar las pruebas existentes.

La suite frontend previa tenía cuatro tests y pasó antes de los cambios; las pruebas nuevas cubren el formateo de moneda y fecha del ticket, incluido el rechazo de importes o fechas inválidos.

### 2.2 Fase GREEN

Se agregaron DTOs inmutables y `ObtenerTicketVentaUseCase`, que carga la venta existente, aplica `Venta.validarAcceso` y mapea sus datos mediante `VentaMapper`. La consulta se ejecuta en una transacción de solo lectura. El endpoint está disponible en `/api/ventas/{id}/ticket` y `/api/v1/ventas/{id}/ticket`; los errores de propiedad y venta inexistente se traducen a HTTP 403 y 404 por el manejo existente.

En frontend, `TicketTermico` muestra los datos devueltos por la API y permite elegir papel de 58 mm u 80 mm. La impresión usa `window.print()` y oculta el resto de la aplicación mediante `@media print`. El punto de venta consulta el ticket después de una respuesta exitosa de registro; si falla la consulta, ofrece reintentar solo el GET del ticket, no la venta. El historial conserva su vista de detalle e incorpora la consulta y reimpresión del ticket.

### 2.3 Fase REFACTOR

- Se reutilizaron el modelo `Venta`, las excepciones de acceso/no encontrado y el repositorio de ventas existente.
- El correlativo y el nombre visible del responsable se encapsularon en el modelo de dominio.
- El mapper mantiene fuera del controlador la conversión entre dominio y DTO.
- No se añadieron escrituras de venta ni de inventario al flujo de consulta/reimpresión.

## 3. Cobertura de pruebas

| Criterio | Evidencia automatizada | Resultado |
| :--- | :--- | :--- |
| CA-01 y CA-02 | `TicketVentaIntegrationTest`: confirma una venta y contrasta encabezado, correlativo, fecha, responsable, producto, lote, cantidad, precio, subtotal y total. | PASS |
| CA-04 | `TicketVentaIntegrationTest`: consulta el ticket por ambas rutas y comprueba que permanecen iguales los conteos de ventas/detalles y el stock del producto/lote. | PASS |
| CA-05 | `ObtenerTicketVentaUseCaseTest`, `VentaControllerTest` y `TicketVentaIntegrationTest`: denegación a otra trabajadora (HTTP 403); administradora y propietaria autorizadas. | PASS |
| Sin autenticación / inexistente | `VentaControllerTest`: HTTP 401 y HTTP 404. | PASS |
| Formato de ticket | `ticketTermicoUtils.test.js`: formato de importes en soles, formato de fecha y rechazo de valores inválidos. | PASS |
| Compatibilidad de impresión | Build y lint de frontend; estilos de impresión para 58 mm y 80 mm. | PASS en compilación; impresora física no verificada |

## 4. Ejecución y evidencia

### Backend

- Comando: `mvn test`, ejecutado desde `backend`.
- Resultado: **182 tests, 0 fallos, 0 errores, 0 omitidos**; proceso con código de salida 0.
- La ejecución en este equipo requirió iniciar el agente Byte Buddy en la JVM de pruebas (`JAVA_TOOL_OPTIONS`) y limitar el heap a 512 MB; sin el agente, Mockito no podía adjuntarse a la JVM.
- La ejecución focal de los tests del caso de uso, modelo y controlador pasó con 16 tests; la integración HU-09 pasó con 3 tests.
- No se pudo usar `mvnw.cmd`: el checkout no contiene `backend/.mvn/wrapper/maven-wrapper.properties`. Se utilizó el Maven instalado.
- Infraestructura de integración: H2 en modo compatible con SQL Server, MockMvc y JWT generados por el flujo de autenticación de la aplicación.

### Frontend

- `npm test`: **7 tests aprobados**, 0 fallos.
- `npm run lint`: PASS.
- `npm run build`: PASS.
- Se restauraron las dependencias bloqueadas con `npm ci` porque `vite` y `oxlint` no estaban disponibles localmente antes de la restauración.

## 5. Límites de verificación

La prueba de integración verifica el contenido JSON y el efecto nulo de reimpresión en base de datos. El build y el lint verifican los artefactos frontend, pero no se dispuso de una miniimpresora térmica para comprobar físicamente el ancho, los saltos de papel o la configuración del controlador. La selección de 58/80 mm y la vista de impresión se deben confirmar en el diálogo de impresión del navegador con el dispositivo de la botica antes de su puesta en producción.

## 6. Entregable

Ticket interno consultable e imprimible desde la confirmación de venta y desde el historial, con acceso controlado y sin duplicidad de operaciones ni descuento adicional de stock.
