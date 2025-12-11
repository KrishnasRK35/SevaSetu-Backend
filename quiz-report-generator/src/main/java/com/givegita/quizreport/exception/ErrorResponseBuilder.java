package com.givegita.quizreport.exception;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Utility class for creating standardized error responses
 */
public class ErrorResponseBuilder {
    
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    public static Map<String, Object> buildErrorResponse(String errorCode, String message, String details, String hint) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("timestamp", LocalDateTime.now().format(TIMESTAMP_FORMAT));
        errorResponse.put("success", false);
        errorResponse.put("error", errorCode);
        errorResponse.put("message", message);
        
        if (details != null && !details.isEmpty()) {
            errorResponse.put("details", details);
        }
        
        if (hint != null && !hint.isEmpty()) {
            errorResponse.put("hint", hint);
        }
        
        return errorResponse;
    }
    
    public static Map<String, Object> buildValidationErrorResponse(String message, Map<String, String> fieldErrors) {
        Map<String, Object> errorResponse = buildErrorResponse("VALIDATION_ERROR", message, null, 
            "Please check the field errors and provide valid input");
        errorResponse.put("fieldErrors", fieldErrors);
        return errorResponse;
    }
    
    public static Map<String, Object> buildSuccessResponse(Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now().format(TIMESTAMP_FORMAT));
        response.put("success", true);
        response.put("data", data);
        return response;
    }
}