package com.givegita.quizreport.model;

public class ProcessedResult {
    private Integer rank;
    private String name;
    private Integer marks;
    private String duration;
    private String remarks;
    private String mobile;
    
    public ProcessedResult() {}
    
    public ProcessedResult(String name, Integer marks, String duration) {
        this.name = name;
        this.marks = marks;
        this.duration = duration;
    }
    
    public ProcessedResult(Integer rank, String name, Integer marks, String duration, String remarks, String mobile) {
        this.rank = rank;
        this.name = name;
        this.marks = marks;
        this.duration = duration;
        this.remarks = remarks;
        this.mobile = mobile;
    }

    public Integer getRank() { return rank; }
    public void setRank(Integer rank) { this.rank = rank; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getMarks() { return marks; }
    public void setMarks(Integer marks) { this.marks = marks; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }
}
