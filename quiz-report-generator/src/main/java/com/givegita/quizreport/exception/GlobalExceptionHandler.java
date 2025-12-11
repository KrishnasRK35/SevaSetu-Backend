package com.givegita.quizreport.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import jakarta.validation.ConstraintViolationException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.core.JsonParseException;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@ControllerAdvice
public class GlobalExceptionHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(MethodArgumentNotValidException ex) {
        logger.error("Validation error: {}", ex.getMessage());
        
        Map<String, String> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                    fieldError -> fieldError.getField(),
                    fieldError -> fieldError.getDefaultMessage(),
                    (existing, replacement) -> existing
                ));
        
        Map<String, Object> errorResponse = ErrorResponseBuilder.buildValidationErrorResponse(
            "Invalid input data provided", fieldErrors);
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }
    
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(ConstraintViolationException ex) {
        logger.error("Constraint violation: {}", ex.getMessage());
        
        String details = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining(", "));
        
        Map<String, Object> errorResponse = ErrorResponseBuilder.buildErrorResponse(
            "VALIDATION_ERROR", "Input validation constraints violated", details, 
            "Please check the validation errors and provide valid input");
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }
    
    @ExceptionHandler({JsonParseException.class, JsonMappingException.class})
    public ResponseEntity<Map<String, Object>> handleJsonErrors(Exception ex) {
        logger.error("JSON processing error: {}", ex.getMessage(), ex);
        
        Map<String, Object> errorResponse = ErrorResponseBuilder.buildErrorResponse(
            "JSON_PARSE_ERROR", "The request body contains invalid JSON", ex.getMessage(), 
            "Please check your JSON syntax and try again");
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }
    
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        logger.error("HTTP message not readable: {}", ex.getMessage(), ex);
        
        Map<String, Object> errorResponse = ErrorResponseBuilder.buildErrorResponse(
            "INVALID_REQUEST_FORMAT", "Request body is missing or malformed", ex.getMessage(), 
            "Ensure your request has a valid JSON body with required fields");
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }
    
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        logger.error("Type mismatch error: {}", ex.getMessage());
        
        String message = String.format("Parameter '%s' should be of type %s but received: %s", 
                ex.getName(), ex.getRequiredType().getSimpleName(), ex.getValue());
        
        Map<String, Object> errorResponse = ErrorResponseBuilder.buildErrorResponse(
            "TYPE_MISMATCH_ERROR", message, null, 
            "Please provide the parameter in the correct format");
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }
    
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
        logger.error("Unsupported media type: {}", ex.getMessage());
        
        String details = "Supported types: " + ex.getSupportedMediaTypes().toString();
        
        Map<String, Object> errorResponse = ErrorResponseBuilder.buildErrorResponse(
            "UNSUPPORTED_MEDIA_TYPE", "The request content type is not supported", details, 
            "Use 'application/json' as the Content-Type header");
        
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(errorResponse);
    }
    
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        logger.error("Method not supported: {}", ex.getMessage());
        
        String message = String.format("HTTP method '%s' is not supported for this endpoint", ex.getMethod());
        String details = "Supported methods: " + ex.getSupportedHttpMethods().toString();
        
        Map<String, Object> errorResponse = ErrorResponseBuilder.buildErrorResponse(
            "METHOD_NOT_ALLOWED", message, details, 
            "Use one of the supported HTTP methods");
        
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(errorResponse);
    }
    
    @ExceptionHandler(QuizReportException.class)
    public ResponseEntity<Map<String, Object>> handleQuizReportException(QuizReportException ex) {
        logger.error("Quiz report error [{}]: {}", ex.getErrorCode(), ex.getMessage(), ex);
        
        Map<String, Object> errorResponse = ErrorResponseBuilder.buildErrorResponse(
            ex.getErrorCode(), ex.getMessage(), null, 
            "Please check your request parameters and try again");
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }
    
    @ExceptionHandler(QuizApiException.class)
    public ResponseEntity<Map<String, Object>> handleQuizApiException(QuizApiException ex) {
        logger.error("Quiz API error [{}]: {}", ex.getErrorCode(), ex.getMessage(), ex);
        
        String details = "Status Code: " + ex.getStatusCode();
        
        Map<String, Object> errorResponse = ErrorResponseBuilder.buildErrorResponse(
            ex.getErrorCode(), ex.getMessage(), details, 
            "There was an issue accessing the quiz data. Please verify the quiz code and try again");
        
        HttpStatus status = ex.getStatusCode() >= 500 ? 
            HttpStatus.INTERNAL_SERVER_ERROR : HttpStatus.BAD_REQUEST;
        
        return ResponseEntity.status(status).body(errorResponse);
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        logger.error("Unexpected error: {}", ex.getMessage(), ex);
        
        Map<String, Object> errorResponse = ErrorResponseBuilder.buildErrorResponse(
            "INTERNAL_SERVER_ERROR", "An unexpected error occurred", ex.getMessage(), 
            "Please try again later or contact support if the problem persists");
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }
}
