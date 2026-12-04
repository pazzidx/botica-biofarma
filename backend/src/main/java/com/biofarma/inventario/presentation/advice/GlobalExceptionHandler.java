package com.biofarma.inventario.presentation.advice;

import com.biofarma.inventario.domain.exception.AccesoVentaDenegadoException;
import com.biofarma.inventario.domain.exception.CodigoMedicamentoDuplicadoException;
import com.biofarma.inventario.domain.exception.CodigoUsuarioDuplicadoException;
import com.biofarma.inventario.domain.exception.CredencialesInvalidasException;
import com.biofarma.inventario.domain.exception.DatosIngresoInvalidosException;
import com.biofarma.inventario.domain.exception.DatosInventarioInconsistentesException;
import com.biofarma.inventario.domain.exception.DatosMedicamentoInvalidosException;
import com.biofarma.inventario.domain.exception.DatosUsuarioInvalidosException;
import com.biofarma.inventario.domain.exception.DatosVentaInvalidosException;
import com.biofarma.inventario.domain.exception.FechaReporteInvalidaException;
import com.biofarma.inventario.domain.exception.LoteDuplicadoException;
import com.biofarma.inventario.domain.exception.MedicamentoInactivoException;
import com.biofarma.inventario.domain.exception.MedicamentoNoEncontradoException;
import com.biofarma.inventario.domain.exception.OperacionNoPermitidaException;
import com.biofarma.inventario.domain.exception.RolNoEncontradoException;
import com.biofarma.inventario.domain.exception.StockInsuficienteException;
import com.biofarma.inventario.domain.exception.UsuarioNoEncontradoException;
import com.biofarma.inventario.domain.exception.VentaNoEncontradaException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Manejador global de excepciones REST que traduce errores de dominio, validación y seguridad
 * a respuestas HTTP estandarizadas en español (ApiErrorResponse).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String ERROR_VALIDACION_NEGOCIO = "Validación de negocio";
    private static final String ERROR_CODIGO_DUPLICADO = "Código duplicado";
    private static final String ERROR_ACCESO_DENEGADO = "Acceso denegado";

    // -------------------------------------------------------------------------
    // Validación de entrada
    // -------------------------------------------------------------------------

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Datos inválidos",
                "Por favor revise los campos obligatorios del formulario.",
                request.getRequestURI(),
                fieldErrors
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Solicitud inválida",
                "El cuerpo de la petición es inválido o tiene un formato JSON incorrecto.",
                request
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Parámetro inválido",
                "Uno de los parámetros enviados no tiene el formato esperado.",
                request
        );
    }

    // -------------------------------------------------------------------------
    // Seguridad y autenticación
    // -------------------------------------------------------------------------

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCredentials(
            CredencialesInvalidasException ex,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "Credenciales inválidas",
                "El código de usuario o la contraseña son incorrectos.",
                request
        );
    }

    @ExceptionHandler(JwtException.class)
    public ResponseEntity<ApiErrorResponse> handleJwtException(
            JwtException ex,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "Token inválido",
                "El token de sesión es inválido o ha expirado.",
                request
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthenticationException(
            AuthenticationException ex,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "No autorizado",
                "Debe iniciar sesión para acceder a este recurso.",
                request
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.FORBIDDEN,
                ERROR_ACCESO_DENEGADO,
                "No tiene permisos para ejecutar esta operación.",
                request
        );
    }

    // -------------------------------------------------------------------------
    // Validaciones de negocio (400 Bad Request)
    // -------------------------------------------------------------------------

    @ExceptionHandler({
        DatosUsuarioInvalidosException.class,
        DatosMedicamentoInvalidosException.class,
        DatosIngresoInvalidosException.class
    })
    public ResponseEntity<ApiErrorResponse> handleBusinessValidation(
            RuntimeException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, ERROR_VALIDACION_NEGOCIO, ex.getMessage(), request);
    }

    @ExceptionHandler(DatosVentaInvalidosException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidVenta(
            DatosVentaInvalidosException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, "Venta inválida", ex.getMessage(), request);
    }

    @ExceptionHandler(FechaReporteInvalidaException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidReportDate(
            FechaReporteInvalidaException ex,
            HttpServletRequest request
    ) {
        return buildFieldErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Fecha inválida",
                ex.getMessage(),
                request,
                "fecha",
                ex.getMessage()
        );
    }

    // -------------------------------------------------------------------------
    // Recursos no encontrados (404 Not Found)
    // -------------------------------------------------------------------------

    @ExceptionHandler(RolNoEncontradoException.class)
    public ResponseEntity<ApiErrorResponse> handleRoleNotFound(
            RolNoEncontradoException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "Rol no encontrado", ex.getMessage(), request);
    }

    @ExceptionHandler(UsuarioNoEncontradoException.class)
    public ResponseEntity<ApiErrorResponse> handleUserNotFound(
            UsuarioNoEncontradoException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "Usuario no encontrado", ex.getMessage(), request);
    }

    @ExceptionHandler(MedicamentoNoEncontradoException.class)
    public ResponseEntity<ApiErrorResponse> handleMedicamentoNotFound(
            MedicamentoNoEncontradoException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "Medicamento no encontrado", ex.getMessage(), request);
    }

    @ExceptionHandler(VentaNoEncontradaException.class)
    public ResponseEntity<ApiErrorResponse> handleVentaNotFound(
            VentaNoEncontradaException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "Venta no encontrada", ex.getMessage(), request);
    }

    // -------------------------------------------------------------------------
    // Restricciones de negocio (403 Forbidden)
    // -------------------------------------------------------------------------

    @ExceptionHandler(OperacionNoPermitidaException.class)
    public ResponseEntity<ApiErrorResponse> handleOperationNotAllowed(
            OperacionNoPermitidaException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.FORBIDDEN, "Operación no permitida", ex.getMessage(), request);
    }

    @ExceptionHandler(AccesoVentaDenegadoException.class)
    public ResponseEntity<ApiErrorResponse> handleVentaAccessDenied(
            AccesoVentaDenegadoException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.FORBIDDEN, ERROR_ACCESO_DENEGADO, ex.getMessage(), request);
    }

    // -------------------------------------------------------------------------
    // Conflictos de dominio e integridad (409 Conflict)
    // -------------------------------------------------------------------------

    @ExceptionHandler(CodigoUsuarioDuplicadoException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateUserCode(
            CodigoUsuarioDuplicadoException ex,
            HttpServletRequest request
    ) {
        return buildFieldErrorResponse(
                HttpStatus.CONFLICT,
                ERROR_CODIGO_DUPLICADO,
                ex.getMessage(),
                request,
                "codigoUsuario",
                ex.getMessage()
        );
    }

    @ExceptionHandler(CodigoMedicamentoDuplicadoException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateMedicamentoCode(
            CodigoMedicamentoDuplicadoException ex,
            HttpServletRequest request
    ) {
        return buildFieldErrorResponse(
                HttpStatus.CONFLICT,
                ERROR_CODIGO_DUPLICADO,
                ex.getMessage(),
                request,
                "codigoProducto",
                ex.getMessage()
        );
    }

    @ExceptionHandler(DatosInventarioInconsistentesException.class)
    public ResponseEntity<ApiErrorResponse> handleInconsistentInventory(
            DatosInventarioInconsistentesException ex,
            HttpServletRequest request
    ) {
        log.error("Inconsistencia detectada en inventario durante consulta en {}: {}",
                request.getRequestURI(), ex.getMessage());
        return buildResponse(HttpStatus.CONFLICT, "Inconsistencia de inventario", ex.getMessage(), request);
    }

    @ExceptionHandler(MedicamentoInactivoException.class)
    public ResponseEntity<ApiErrorResponse> handleInactiveMedicamento(
            MedicamentoInactivoException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, "Medicamento inactivo", ex.getMessage(), request);
    }

    @ExceptionHandler(LoteDuplicadoException.class)
    public ResponseEntity<ApiErrorResponse> handleLoteDuplicado(
            LoteDuplicadoException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, "Lote duplicado", ex.getMessage(), request);
    }

    @ExceptionHandler(StockInsuficienteException.class)
    public ResponseEntity<ApiErrorResponse> handleStockInsuficiente(
            StockInsuficienteException ex,
            HttpServletRequest request
    ) {
        return buildFieldErrorResponse(
                HttpStatus.CONFLICT,
                "Stock insuficiente",
                ex.getMessage(),
                request,
                "cantidadDisponible",
                String.valueOf(ex.getDisponible())
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.CONFLICT,
                "Conflicto de integridad",
                "Ya existe un registro con los mismos datos únicos.",
                request
        );
    }

    // -------------------------------------------------------------------------
    // Catch-all (500 Internal Server Error)
    // -------------------------------------------------------------------------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error("Error inesperado procesando {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno",
                "Ocurrió un error interno al procesar la solicitud.",
                request
        );
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String error,
            String message,
            HttpServletRequest request
    ) {
        return buildResponse(status, error, message, request.getRequestURI(), Map.of());
    }

    private ResponseEntity<ApiErrorResponse> buildFieldErrorResponse(
            HttpStatus status,
            String error,
            String message,
            HttpServletRequest request,
            String field,
            String fieldMessage
    ) {
        return buildResponse(status, error, message, request.getRequestURI(), Map.of(field, fieldMessage));
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String error,
            String message,
            String path,
            Map<String, String> fieldErrors
    ) {
        ApiErrorResponse body = new ApiErrorResponse(
                LocalDateTime.now(),
                status.value(),
                error,
                message,
                path,
                fieldErrors
        );
        return ResponseEntity.status(status).body(body);
    }
}
