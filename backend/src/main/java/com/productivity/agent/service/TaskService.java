package com.productivity.agent.service;

import com.productivity.agent.dto.TaskRequest;
import com.productivity.agent.dto.TaskResponse;
import com.productivity.agent.exception.TaskNotFoundException;
import com.productivity.agent.model.Task;
import com.productivity.agent.model.TaskStatus;
import com.productivity.agent.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskService.class);

    private static final Pattern RRULE_PATTERN = Pattern.compile("^FREQ=(DAILY|WEEKLY|MONTHLY|YEARLY)(;.*)?$", Pattern.CASE_INSENSITIVE);

    private final TaskRepository taskRepository;
    private final GoogleCalendarService googleCalendarService;
    private final ActivityService activityService;

    public TaskService(TaskRepository taskRepository, GoogleCalendarService googleCalendarService,
                       ActivityService activityService) {
        this.taskRepository = taskRepository;
        this.googleCalendarService = googleCalendarService;
        this.activityService = activityService;
    }

    @Transactional
    public TaskResponse create(TaskRequest request, Long userId) {
        validateRecurrenceRule(request.getRecurrenceRule(), request.isRecurring());
        Task task = new Task();
        task.setUserId(userId);
        task.setTitle(request.getTitle());
        task.setType(request.getType());
        task.setStatus(TaskStatus.PENDING);
        task.setPriority(request.getPriority());
        task.setDueDate(request.getDueDate());
        task.setRecurring(request.isRecurring());
        task.setRecurrenceRule(request.isRecurring() ? request.getRecurrenceRule() : null);
        task.setNotes(request.getNotes());
        task = taskRepository.save(task);
        log.info("Created task id={} title={}", task.getId(), task.getTitle());
        activityService.record(userId, com.productivity.agent.model.UserActivity.TASK_CREATED, "title=" + task.getTitle());
        syncTaskToCalendar(task);
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse update(Long id, TaskRequest request, Long userId) {
        Task task = taskRepository.findByIdAndUserId(id, userId).orElseThrow(() -> new TaskNotFoundException(id));
        validateRecurrenceRule(request.getRecurrenceRule(), request.isRecurring());
        task.setTitle(request.getTitle());
        task.setType(request.getType());
        task.setPriority(request.getPriority());
        task.setDueDate(request.getDueDate());
        task.setRecurring(request.isRecurring());
        task.setRecurrenceRule(request.isRecurring() ? request.getRecurrenceRule() : null);
        task.setNotes(request.getNotes());
        task = taskRepository.save(task);
        log.info("Updated task id={}", id);
        activityService.record(userId, com.productivity.agent.model.UserActivity.TASK_UPDATED, "id=" + id);
        syncTaskToCalendar(task);
        return TaskResponse.from(task);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Task task = taskRepository.findByIdAndUserId(id, userId).orElseThrow(() -> new TaskNotFoundException(id));
        deleteFromCalendarIfPresent(task);
        activityService.record(userId, com.productivity.agent.model.UserActivity.TASK_DELETED, "id=" + id);
        taskRepository.delete(task);
        log.info("Deleted task id={}", id);
    }

    public TaskResponse getById(Long id, Long userId) {
        Task task = taskRepository.findByIdAndUserId(id, userId).orElseThrow(() -> new TaskNotFoundException(id));
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse addDuration(Long id, Long userId, int addMinutes) {
        Task task = taskRepository.findByIdAndUserId(id, userId).orElseThrow(() -> new TaskNotFoundException(id));
        int current = task.getDurationMinutes() != null ? task.getDurationMinutes() : 0;
        task.setDurationMinutes(current + addMinutes);
        task = taskRepository.save(task);
        log.info("Added {} min to task id={}, total={} min", addMinutes, id, task.getDurationMinutes());
        return TaskResponse.from(task);
    }

    public List<TaskResponse> list(Long userId, TaskStatus status, com.productivity.agent.model.TaskType type, LocalDate from, LocalDate to) {
        if (userId == null) {
            return List.of();
        }
        List<Task> tasks;
        if (from != null && to != null) {
            tasks = taskRepository.findByUserIdAndDueDateBetweenOrderByDueDateAsc(userId, from, to);
        } else {
            tasks = status != null
                ? taskRepository.findByUserIdAndStatus(userId, status)
                : taskRepository.findByUserIdOrderByDueDateAsc(userId);
        }
        if (type != null) {
            tasks = tasks.stream().filter(t -> t.getType() == type).collect(Collectors.toList());
        }
        return tasks.stream().map(TaskResponse::from).collect(Collectors.toList());
    }

    public List<Task> findDueInRange(Long userId, LocalDate from, LocalDate to) {
        if (userId == null) return List.of();
        return taskRepository.findByUserIdAndDueDateBetweenOrderByDueDateAsc(userId, from, to)
            .stream().filter(t -> t.getStatus() == TaskStatus.PENDING).collect(Collectors.toList());
    }

    public List<Task> findOverdue(Long userId) {
        if (userId == null) return List.of();
        return taskRepository.findByUserIdAndStatusAndDueDateBefore(userId, TaskStatus.PENDING, LocalDate.now());
    }

    public Task getEntityById(Long id, Long userId) {
        return taskRepository.findByIdAndUserId(id, userId).orElseThrow(() -> new TaskNotFoundException(id));
    }

    private void validateRecurrenceRule(String rule, boolean recurring) {
        if (recurring && (rule == null || rule.isBlank())) {
            throw new IllegalArgumentException("Recurrence rule is required when recurring is true");
        }
        if (rule != null && !rule.isBlank() && !RRULE_PATTERN.matcher(rule.trim()).find()) {
            throw new IllegalArgumentException("Invalid RRULE format; expected FREQ=DAILY|WEEKLY|MONTHLY|YEARLY");
        }
    }

    private void syncTaskToCalendar(Task task) {
        try {
            if (task.getDueDate() != null) {
                googleCalendarService.syncTaskToCalendar(task);
            }
        } catch (Exception e) {
            log.warn("Calendar sync failed for task {}: {}", task.getId(), e.getMessage());
        }
    }

    private void deleteFromCalendarIfPresent(Task task) {
        try {
            if (task.getGoogleEventId() != null) {
                googleCalendarService.deleteEvent(task.getGoogleEventId(), task.getUserId());
            }
        } catch (Exception e) {
            log.warn("Calendar delete failed for event {}: {}", task.getGoogleEventId(), e.getMessage());
        }
    }
}
