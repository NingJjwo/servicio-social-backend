package com.mgj.servicio_social.exception;

import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ModeloGenerico> handleValidationException(MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> String.format("%s: %s", error.getField(), error.getDefaultMessage()))
                .collect(Collectors.joining(", "));
        log.error("Error de validación: {}", details);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                GenericResponse.builder()
                        .mensaje("Datos de entrada inválidos: " + details)
                        .build()
        );
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ModeloGenerico> handleResourceNotFoundException(ResourceNotFoundException ex) {
        log.error("Recurso no encontrado: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(GenericResponse.builder()
                        .mensaje(ex.getMessage())
                        .build());
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ModeloGenerico> handleBadRequestException(BadRequestException ex) {
        log.error("Solicitud incorrecta: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(GenericResponse.builder()
                        .mensaje(ex.getMessage())
                        .build());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ModeloGenerico> handleConflictException(ConflictException ex) {
        log.error("Conflicto de datos: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(GenericResponse.builder()
                        .mensaje(ex.getMessage())
                        .build());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ModeloGenerico> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex) {
        log.error("Archivo demasiado grande: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(GenericResponse.builder()
                        .mensaje("El archivo supera el tamaño máximo permitido")
                        .build());
    }


    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ModeloGenerico> handleAccessDeniedException(AccessDeniedException ex) {
        log.warn("Acceso denegado: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(GenericResponse.builder()
                        .mensaje("No tiene permisos para realizar esta acción")
                        .build());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ModeloGenerico> handleRuntimeException(RuntimeException ex) {
        log.error("Error inesperado de ejecución: ", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(GenericResponse.builder()
                        .mensaje("Ocurrió un error inesperado en el sistema")
                        .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ModeloGenerico> handleGenericException(Exception ex) {
        log.error("Error interno del servidor: ", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(GenericResponse.builder()
                        .mensaje("Ocurrió un error interno en el servidor")
                        .build());
    }
}
