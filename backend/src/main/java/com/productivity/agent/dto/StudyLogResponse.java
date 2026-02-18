package com.productivity.agent.dto;

import com.productivity.agent.model.StudyLog;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class StudyLogResponse {

    public StudyLogResponse() {}
    public StudyLogResponse(Long id, LocalDate date, BigDecimal hours, String subject, LocalDateTime createdAt) {
        this.id = id;
        this.date = date;
        this.hours = hours;
        this.subject = subject;
        this.createdAt = createdAt;
    }

    private Long id;
    private LocalDate date;
    private BigDecimal hours;
    private String subject;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public BigDecimal getHours() { return hours; }
    public void setHours(BigDecimal hours) { this.hours = hours; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static StudyLogResponse from(StudyLog log) {
        StudyLogResponse r = new StudyLogResponse();
        r.setId(log.getId());
        r.setDate(log.getLogDate());
        r.setHours(log.getHours());
        r.setSubject(log.getSubject());
        r.setCreatedAt(log.getCreatedAt());
        return r;
    }
}
