package com.givegita.quizreport.exception;

/**
 * Custom exception for Quiz API related errors
 */
public class QuizApiException extends RuntimeException {
    
    private final String errorCode;
    private final int statusCode;
    
    public QuizApiException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
        this.errorCode = "QUIZ_API_ERROR";
    }
    
    public QuizApiException(String message, String errorCode, int statusCode) {
        super(message);
        this.errorCode = errorCode;
        this.statusCode = statusCode;
    }
    
    public QuizApiException(String message, int statusCode, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
        this.errorCode = "QUIZ_API_ERROR";
    }
    
    public String getErrorCode() {
        return errorCode;
    }
    
    public int getStatusCode() {
        return statusCode;
    }
}