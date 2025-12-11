package com.givegita.quizreport.exception;

/**
 * Custom exception for Quiz Report related errors
 */
public class QuizReportException extends RuntimeException {
    
    private final String errorCode;
    
    public QuizReportException(String message) {
        super(message);
        this.errorCode = "QUIZ_REPORT_ERROR";
    }
    
    public QuizReportException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
    
    public QuizReportException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "QUIZ_REPORT_ERROR";
    }
    
    public QuizReportException(String message, String errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    public String getErrorCode() {
        return errorCode;
    }
}