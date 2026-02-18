package com.productivity.agent.dto;

import com.productivity.agent.model.Task;
import com.productivity.agent.model.TaskPriority;
import com.productivity.agent.model.TaskStatus;
import com.productivity.agent.model.TaskType;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;
import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class TaskResponse {

    private Long id;
    private String title;
    private TaskType type;
    private TaskStatus status;
    private TaskPriority priority;
    private LocalDate dueDate;
    private boolean recurring;
    private String recurrenceRule;
    private boolean reminderSent5Days;
    private boolean reminderSent1Day;
    private boolean reminderSentSameDay;
    private LocalDateTime createdAt;
    private String notes;
    private String googleEventId;
    private Integer durationMinutes;

    public static TaskResponse from(Task task) {
        TaskResponse r = new TaskResponse();
        r.setId(task.getId());
        r.setTitle(task.getTitle());
        r.setType(task.getType());
        r.setStatus(task.getStatus());
        r.setPriority(task.getPriority());
        r.setDueDate(task.getDueDate());
        r.setRecurring(task.isRecurring());
        r.setRecurrenceRule(task.getRecurrenceRule());
        r.setReminderSent5Days(task.isReminderSent5Days());
        r.setReminderSent1Day(task.isReminderSent1Day());
        r.setReminderSentSameDay(task.isReminderSentSameDay());
        r.setCreatedAt(task.getCreatedAt());
        r.setNotes(task.getNotes());
        r.setGoogleEventId(task.getGoogleEventId());
        r.setDurationMinutes(task.getDurationMinutes());
        return r;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public TaskType getType() { return type; }
    public void setType(TaskType type) { this.type = type; }
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public TaskPriority getPriority() { return priority; }
    public void setPriority(TaskPriority priority) { this.priority = priority; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public boolean isRecurring() { return recurring; }
    public void setRecurring(boolean recurring) { this.recurring = recurring; }
    public String getRecurrenceRule() { return recurrenceRule; }
    public void setRecurrenceRule(String recurrenceRule) { this.recurrenceRule = recurrenceRule; }
    public boolean isReminderSent5Days() { return reminderSent5Days; }
    public void setReminderSent5Days(boolean reminderSent5Days) { this.reminderSent5Days = reminderSent5Days; }
    public boolean isReminderSent1Day() { return reminderSent1Day; }
    public void setReminderSent1Day(boolean reminderSent1Day) { this.reminderSent1Day = reminderSent1Day; }
    public boolean isReminderSentSameDay() { return reminderSentSameDay; }
    public void setReminderSentSameDay(boolean reminderSentSameDay) { this.reminderSentSameDay = reminderSentSameDay; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getGoogleEventId() { return googleEventId; }
    public void setGoogleEventId(String googleEventId) { this.googleEventId = googleEventId; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
}
