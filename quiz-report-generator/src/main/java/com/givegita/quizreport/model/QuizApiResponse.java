package com.givegita.quizreport.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class QuizApiResponse {
    private Boolean success;
    private String messageCode;
    private List<QuizResult> data;

    public Boolean getSuccess() { return success; }
    public void setSuccess(Boolean success) { this.success = success; }

    public String getMessageCode() { return messageCode; }
    public void setMessageCode(String messageCode) { this.messageCode = messageCode; }

    public List<QuizResult> getData() { return data; }
    public void setData(List<QuizResult> data) { this.data = data; }
}
