package com.givegita.quizreport.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public class QuizResult {
    private String quiz;
    private String name;
    private String gender;
    private String category;
    private Integer marks;
    private String mobile;
    private LocalDateTime quizDate;
    private Integer durationInSecond;
    private String duration;

    public String getQuiz() { return quiz; }
    public void setQuiz(String quiz) { this.quiz = quiz; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Integer getMarks() { return marks; }
    public void setMarks(Integer marks) { this.marks = marks; }

    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }

    public LocalDateTime getQuizDate() { return quizDate; }
    public void setQuizDate(LocalDateTime quizDate) { this.quizDate = quizDate; }

    public Integer getDurationInSecond() { return durationInSecond; }
    public void setDurationInSecond(Integer durationInSecond) { this.durationInSecond = durationInSecond; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }
}
