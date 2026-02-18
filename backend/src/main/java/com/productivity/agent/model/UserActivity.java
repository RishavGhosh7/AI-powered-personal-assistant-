package com.productivity.agent.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Records user habits and usage for analytics: chat, tasks, study, settings, etc.
 */
@Entity
@Table(name = "user_activities", indexes = {
    @Index(name = "idx_user_activity_user_created", columnList = "userId, createdAt")
})
public class UserActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, length = 64)
    private String activityType;

    @Column(length = 2000)
    private String details;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public static final String CHAT_OPENED = "CHAT_OPENED";
    public static final String TASK_CREATED = "TASK_CREATED";
    public static final String TASK_UPDATED = "TASK_UPDATED";
    public static final String TASK_COMPLETED = "TASK_COMPLETED";
    public static final String TASK_DELETED = "TASK_DELETED";
    public static final String STUDY_LOGGED = "STUDY_LOGGED";
    public static final String SETTINGS_VIEWED = "SETTINGS_VIEWED";
    public static final String PREFERENCES_UPDATED = "PREFERENCES_UPDATED";
    public static final String DASHBOARD_VIEWED = "DASHBOARD_VIEWED";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getActivityType() { return activityType; }
    public void setActivityType(String activityType) { this.activityType = activityType; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
