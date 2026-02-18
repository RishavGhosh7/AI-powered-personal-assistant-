package com.productivity.agent.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class StudyLogRequest {

    public StudyLogRequest() {}
    public StudyLogRequest(LocalDate date, java.math.BigDecimal hours, String subject) {
        this.date = date;
        this.hours = hours;
        this.subject = subject;
    }

    @NotNull
    private LocalDate date;

    @NotNull
    @DecimalMin("0")
    @DecimalMax("24")
    private java.math.BigDecimal hours;

    private String subject;

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public java.math.BigDecimal getHours() { return hours; }
    public void setHours(java.math.BigDecimal hours) { this.hours = hours; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
}
