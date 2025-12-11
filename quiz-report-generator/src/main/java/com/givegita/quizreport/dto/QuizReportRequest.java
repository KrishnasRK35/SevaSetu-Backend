package com.givegita.quizreport.dto;

import jakarta.validation.constraints.*;

public class QuizReportRequest {
    @NotBlank(message = "Quiz code is required and cannot be empty")
    @Size(min = 3, max = 50, message = "Quiz code must be between 3 and 50 characters")
    private String quizCode;
    
    @NotNull(message = "Total marks is required")
    @Min(value = 1, message = "Total marks must be at least 1")
    @Max(value = 1000, message = "Total marks cannot exceed 1000")
    private Integer totalMarks;
    
    @Size(max = 500, message = "Names to reject cannot exceed 500 characters")
    private String nameToReject; // Comma-separated names to reject from results (optional)
    
    @Size(max = 200, message = "Quiz name cannot exceed 200 characters")
    private String quizName;
    
    @Size(max = 50, message = "Quiz date cannot exceed 50 characters")
    private String quizDate;

    public QuizReportRequest() {
    }

    public QuizReportRequest(String quizCode, Integer totalMarks, String nameToReject, String quizName, String quizDate) {
        this.quizCode = quizCode;
        this.totalMarks = totalMarks;
        this.nameToReject = nameToReject;
        this.quizName = quizName;
        this.quizDate = quizDate;
    }

    public String getQuizCode() {
        return quizCode;
    }

    public void setQuizCode(String quizCode) {
        this.quizCode = quizCode;
    }

    public Integer getTotalMarks() {
        return totalMarks;
    }

    public void setTotalMarks(Integer totalMarks) {
        this.totalMarks = totalMarks;
    }

    public String getNameToReject() {
        return nameToReject;
    }

    public void setNameToReject(String nameToReject) {
        this.nameToReject = nameToReject;
    }

    public String getQuizName() {
        return quizName;
    }

    public void setQuizName(String quizName) {
        this.quizName = quizName;
    }

    public String getQuizDate() {
        return quizDate;
    }

    public void setQuizDate(String quizDate) {
        this.quizDate = quizDate;
    }
}
