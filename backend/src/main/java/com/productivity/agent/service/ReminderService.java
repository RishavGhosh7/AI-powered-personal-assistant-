package com.productivity.agent.service;

import com.productivity.agent.model.Task;
import com.productivity.agent.model.TaskStatus;
import com.productivity.agent.repository.TaskRepository;
import com.productivity.agent.repository.UserPreferencesRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
public class ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);

    private static final String REDIS_KEY_PREFIX = "reminder:task:";
    private static final int REDIS_KEY_DAYS = 7;

    private final TaskRepository taskRepository;
    private final UserPreferencesRepository userPreferencesRepository;
    private final EmailService emailService;
    private final PushNotificationService pushNotificationService;
    private final RedisTemplate<String, Object> redisTemplate;

    public ReminderService(TaskRepository taskRepository, UserPreferencesRepository userPreferencesRepository,
                          EmailService emailService, PushNotificationService pushNotificationService,
                          RedisTemplate<String, Object> redisTemplate) {
        this.taskRepository = taskRepository;
        this.userPreferencesRepository = userPreferencesRepository;
        this.emailService = emailService;
        this.pushNotificationService = pushNotificationService;
        this.redisTemplate = redisTemplate;
    }

    public void checkAndSendReminders() {
        LocalDate today = LocalDate.now();
        List<Task> dueIn5 = taskRepository.findByDueDateBetweenAndStatus(today.plusDays(5), today.plusDays(5), TaskStatus.PENDING);
        List<Task> dueIn1 = taskRepository.findByDueDateBetweenAndStatus(today.plusDays(1), today.plusDays(1), TaskStatus.PENDING);
        List<Task> dueToday = taskRepository.findByDueDateBetweenAndStatus(today, today, TaskStatus.PENDING);

        for (Task task : dueIn5) {
            if (!task.isReminderSent5Days() && markReminderSent(task.getId(), "5d")) {
                sendReminder(task, "5 days before");
                task.setReminderSent5Days(true);
                taskRepository.save(task);
            }
        }
        for (Task task : dueIn1) {
            if (!task.isReminderSent1Day() && markReminderSent(task.getId(), "1d")) {
                sendReminder(task, "1 day before");
                task.setReminderSent1Day(true);
                taskRepository.save(task);
            }
        }
        for (Task task : dueToday) {
            if (!task.isReminderSentSameDay() && markReminderSent(task.getId(), "0d")) {
                sendReminder(task, "due today");
                task.setReminderSentSameDay(true);
                taskRepository.save(task);
            }
        }
    }

    @Transactional
    public void escalateOverdue() {
        List<Task> overdue = taskRepository.findOverdueTasks(TaskStatus.PENDING, LocalDate.now());
        for (Task task : overdue) {
            task.setStatus(TaskStatus.OVERDUE);
            taskRepository.save(task);
            sendReminder(task, "overdue");
        }
    }

    private void sendReminder(Task task, String reminderType) {
        String email = resolveNotificationEmail(task.getUserId());
        emailService.sendReminder(task, email, reminderType);
        pushNotificationService.sendReminder(task, reminderType, task.getUserId());
    }

    private String resolveNotificationEmail(Long userId) {
        if (userId != null) {
            return userPreferencesRepository.findByUserId(userId)
                .map(p -> p.getNotificationEmail() != null ? p.getNotificationEmail() : p.getEmail())
                .orElse(null);
        }
        return userPreferencesRepository.findFirstByOrderByIdAsc()
            .map(p -> p.getNotificationEmail() != null ? p.getNotificationEmail() : p.getEmail())
            .orElse(null);
    }

    private boolean markReminderSent(Long taskId, String suffix) {
        String key = REDIS_KEY_PREFIX + taskId + ":" + suffix;
        Boolean set = redisTemplate.opsForValue().setIfAbsent(key, "1", REDIS_KEY_DAYS, TimeUnit.DAYS);
        return Boolean.TRUE.equals(set);
    }
}
