package com.productivity.agent.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "study_logs", indexes = {
    @Index(name = "idx_study_log_user_date", columnList = "userId, logDate")
})
@NoArgsConstructor
@AllArgsConstructor
public class StudyLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    @Column(nullable = false)
    private LocalDate logDate;

    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal hours;

    @Column(length = 200)
    private String subject;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public static StudyLogBuilder builder() {
        return new StudyLogBuilder();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public LocalDate getLogDate() { return logDate; }
    public void setLogDate(LocalDate logDate) { this.logDate = logDate; }
    public BigDecimal getHours() { return hours; }
    public void setHours(BigDecimal hours) { this.hours = hours; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static class StudyLogBuilder {
        private Long id;
        private Long userId;
        private LocalDate logDate;
        private BigDecimal hours;
        private String subject;
        private LocalDateTime createdAt = LocalDateTime.now();

        public StudyLogBuilder id(Long id) { this.id = id; return this; }
        public StudyLogBuilder userId(Long userId) { this.userId = userId; return this; }
        public StudyLogBuilder logDate(LocalDate logDate) { this.logDate = logDate; return this; }
        public StudyLogBuilder hours(BigDecimal hours) { this.hours = hours; return this; }
        public StudyLogBuilder subject(String subject) { this.subject = subject; return this; }
        public StudyLogBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public StudyLog build() {
            StudyLog log = new StudyLog();
            log.setId(id);
            log.setUserId(userId);
            log.setLogDate(logDate);
            log.setHours(hours);
            log.setSubject(subject);
            log.setCreatedAt(createdAt);
            return log;
        }
    }
}
