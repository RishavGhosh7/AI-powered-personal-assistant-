package com.productivity.agent.dto;

import com.productivity.agent.model.TaskPriority;
import com.productivity.agent.model.TaskType;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExtractedTaskDto {

    private String title;
    private TaskType type;
    private LocalDate dueDate;
    private Boolean recurring;
    private String recurrenceRule;
    private TaskPriority priority;
    private String notes;
    private boolean needsClarification;
    private String clarificationMessage;

    public static ExtractedTaskDtoBuilder builder() {
        return new ExtractedTaskDtoBuilder();
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public TaskType getType() { return type; }
    public void setType(TaskType type) { this.type = type; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public Boolean getRecurring() { return recurring; }
    public void setRecurring(Boolean recurring) { this.recurring = recurring; }
    public String getRecurrenceRule() { return recurrenceRule; }
    public void setRecurrenceRule(String recurrenceRule) { this.recurrenceRule = recurrenceRule; }
    public TaskPriority getPriority() { return priority; }
    public void setPriority(TaskPriority priority) { this.priority = priority; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isNeedsClarification() { return needsClarification; }
    public void setNeedsClarification(boolean needsClarification) { this.needsClarification = needsClarification; }
    public String getClarificationMessage() { return clarificationMessage; }
    public void setClarificationMessage(String clarificationMessage) { this.clarificationMessage = clarificationMessage; }

    public static class ExtractedTaskDtoBuilder {
        private String title;
        private TaskType type;
        private LocalDate dueDate;
        private Boolean recurring;
        private String recurrenceRule;
        private TaskPriority priority;
        private String notes;
        private boolean needsClarification;
        private String clarificationMessage;
        public ExtractedTaskDtoBuilder title(String t) { this.title = t; return this; }
        public ExtractedTaskDtoBuilder type(TaskType t) { this.type = t; return this; }
        public ExtractedTaskDtoBuilder dueDate(LocalDate d) { this.dueDate = d; return this; }
        public ExtractedTaskDtoBuilder recurring(Boolean r) { this.recurring = r; return this; }
        public ExtractedTaskDtoBuilder recurrenceRule(String r) { this.recurrenceRule = r; return this; }
        public ExtractedTaskDtoBuilder priority(TaskPriority p) { this.priority = p; return this; }
        public ExtractedTaskDtoBuilder notes(String n) { this.notes = n; return this; }
        public ExtractedTaskDtoBuilder needsClarification(boolean n) { this.needsClarification = n; return this; }
        public ExtractedTaskDtoBuilder clarificationMessage(String c) { this.clarificationMessage = c; return this; }
        public ExtractedTaskDto build() {
            ExtractedTaskDto dto = new ExtractedTaskDto();
            dto.setTitle(title);
            dto.setType(type);
            dto.setDueDate(dueDate);
            dto.setRecurring(recurring);
            dto.setRecurrenceRule(recurrenceRule);
            dto.setPriority(priority);
            dto.setNotes(notes);
            dto.setNeedsClarification(needsClarification);
            dto.setClarificationMessage(clarificationMessage);
            return dto;
        }
    }
}
