package com.soham.taskmanager.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.Arrays;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;


/**
 * Global exception handler that catches exceptions thrown by controllers
 * and returns consistent, structured JSON error responses.
 *
 * <p>Every error body contains {@code timestamp}, {@code status} and {@code error};
 * most also carry a human-readable {@code message}.</p>
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handle resource not found (404).
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex) {
        
        return buildError(HttpStatus.NOT_FOUND, "Not Found", ex.getMessage());
    }

    /**
     * Handle requests for paths that map to no endpoint or static file (404),
     * e.g. {@code /api/unknown}. Previously these reached the catch-all as 500s.
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNoResource(NoResourceFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, "Not Found", "No endpoint found for '/" + ex.getResourcePath() + "'");
    }

    /**
     * Handle validation errors (400) — returns field-level error messages.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(MethodArgumentNotValidException ex) {
        
        // Sorted by field name so the response is deterministic; if a field has several
        // violations, the first one reported is kept instead of an arbitrary last one.
        Map<String, String> fieldErrors = new TreeMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }

        Map<String, Object> body = baseBody(HttpStatus.BAD_REQUEST, "Validation Failed");
        
        body.put("fieldErrors", fieldErrors);
        
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handle illegal argument errors (400).
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "Bad Request", ex.getMessage());
    }

    /**
     * Handle path/query parameters that cannot be converted to the expected type (400),
     * e.g. {@code /api/tasks/abc} or {@code ?status=UNKNOWN}.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        
        String message = "Invalid value '" + ex.getValue() + "' for parameter '" + ex.getName() + "'"
                + allowedValuesSuffix(ex.getRequiredType());
        
        return buildError(HttpStatus.BAD_REQUEST, "Bad Request", message);
    }

    /**
     * Handle malformed or unreadable JSON request bodies (400).
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadableBody(HttpMessageNotReadableException ex) {
        // Well-formed JSON with a value of the wrong type (e.g. "priority": "URGENT")
        // gets a message naming the field and, for enums, the accepted values.
        if (ex.getCause() instanceof InvalidFormatException invalid && !invalid.getPath().isEmpty()) {
            
            String field = invalid.getPath().get(invalid.getPath().size() - 1).getFieldName();
            String message = "Invalid value '" + invalid.getValue() + "' for field '" + field + "'"
                    + allowedValuesSuffix(invalid.getTargetType());
            
            return buildError(HttpStatus.BAD_REQUEST, "Bad Request", message);
        }
        return buildError(HttpStatus.BAD_REQUEST, "Bad Request", "Malformed or unreadable request body");
    }

    /**
     * Handle requests using an HTTP method the endpoint does not support (405),
     * e.g. {@code DELETE /api/tasks}. Without this the catch-all turned them into 500s.
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return buildError(HttpStatus.METHOD_NOT_ALLOWED, "Method Not Allowed",
                "Method '" + ex.getMethod() + "' is not supported for this endpoint");
    }

    /**
     * Handle request bodies sent with an unsupported Content-Type (415),
     * e.g. a POST with {@code text/plain} instead of {@code application/json}.
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        return buildError(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported Media Type",
                "Content-Type '" + ex.getContentType() + "' is not supported; use application/json");
    }

    /**
     * Catch-all handler for unexpected errors (500).
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        
        // The client only sees a generic message, so the stack trace must be logged
        // here or the root cause of a 500 is lost entirely.
        log.error("Unhandled exception while processing request", ex);
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "An unexpected error occurred");
    }

    // --- Helpers ---

    /** For enum types, returns ". Must be one of: A, B, C"; otherwise an empty string. */
    private static String allowedValuesSuffix(Class<?> type) {
        
        if (type == null || !type.isEnum()) {
            return "";
        }
        return ". Must be one of: " + Arrays.stream(type.getEnumConstants())
                .map(String::valueOf)
                .collect(Collectors.joining(", "));
    }

    private static Map<String, Object> baseBody(HttpStatus status, String error) {
        
        Map<String, Object> body = new LinkedHashMap<>();
        
        body.put("timestamp", LocalDateTime.now().toString());
        
        body.put("status", status.value());
        
        body.put("error", error);
        
        return body;
    }

    private static ResponseEntity<Map<String, Object>> buildError(HttpStatus status, String error, String message) {
        Map<String, Object> body = baseBody(status, error);
        body.put("message", message);
        return new ResponseEntity<>(body, status);
    }
}
