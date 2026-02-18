package com.productivity.agent.service;

import com.productivity.agent.ai.OllamaClient;
import com.productivity.agent.ai.PromptTemplates;
import com.productivity.agent.dto.StudyLogRequest;
import com.productivity.agent.dto.StudyLogResponse;
import com.productivity.agent.model.StudyLog;
import com.productivity.agent.model.TaskStatus;
import com.productivity.agent.repository.StudyLogRepository;
import com.productivity.agent.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsService.class);

    private final StudyLogRepository studyLogRepository;
    private final TaskRepository taskRepository;
    private final OllamaClient ollamaClient;
    private final PromptTemplates promptTemplates;
    private final ActivityService activityService;

    public AnalyticsService(StudyLogRepository studyLogRepository, TaskRepository taskRepository,
                            OllamaClient ollamaClient, PromptTemplates promptTemplates,
                            ActivityService activityService) {
        this.studyLogRepository = studyLogRepository;
        this.taskRepository = taskRepository;
        this.ollamaClient = ollamaClient;
        this.promptTemplates = promptTemplates;
        this.activityService = activityService;
    }

    public StudyLogResponse logStudy(StudyLogRequest request, Long userId) {
        StudyLog log = StudyLog.builder()
            .userId(userId)
            .logDate(request.getDate())
            .hours(request.getHours())
            .subject(request.getSubject())
            .build();
        log = studyLogRepository.save(log);
        activityService.record(userId, com.productivity.agent.model.UserActivity.STUDY_LOGGED,
            "hours=" + request.getHours() + (request.getSubject() != null ? ",subject=" + request.getSubject() : ""));
        return StudyLogResponse.from(log);
    }

    public List<StudyLogResponse> getStudyLogs(LocalDate from, LocalDate to, Long userId) {
        if (userId != null) {
            return studyLogRepository.findByUserIdAndLogDateBetween(userId, from, to).stream()
                .map(StudyLogResponse::from)
                .collect(Collectors.toList());
        }
        return studyLogRepository.findAll().stream()
            .filter(s -> !s.getLogDate().isBefore(from) && !s.getLogDate().isAfter(to))
            .map(StudyLogResponse::from)
            .collect(Collectors.toList());
    }

    public BigDecimal getWeeklyStudyHours(Long userId, LocalDate from, LocalDate to) {
        List<StudyLog> logs = userId != null
            ? studyLogRepository.findByUserIdAndLogDateBetween(userId, from, to)
            : studyLogRepository.findAll().stream()
                .filter(s -> !s.getLogDate().isBefore(from) && !s.getLogDate().isAfter(to))
                .collect(Collectors.toList());
        return logs.stream().map(StudyLog::getHours).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getProductivitySummary(Long userId, LocalDate weekStart) {
        LocalDate weekEnd = weekStart.plusDays(6);
        long completed = userId != null
            ? taskRepository.findByUserIdAndDueDateBetweenOrderByDueDateAsc(userId, weekStart, weekEnd).stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count()
            : taskRepository.findByDueDateBetweenAndStatus(weekStart, weekEnd, TaskStatus.COMPLETED).size();
        long pending = userId != null
            ? taskRepository.findByUserIdAndDueDateBetweenOrderByDueDateAsc(userId, weekStart, weekEnd).stream().filter(t -> t.getStatus() == TaskStatus.PENDING).count()
            : taskRepository.findByDueDateBetweenAndStatus(weekStart, weekEnd, TaskStatus.PENDING).size();
        long overdue = userId != null
            ? taskRepository.findByUserIdAndStatusAndDueDateBefore(userId, TaskStatus.PENDING, weekEnd).size()
            : taskRepository.findOverdueTasks(TaskStatus.PENDING, weekEnd).size();
        BigDecimal studyHours = getWeeklyStudyHours(userId, weekStart, weekEnd);
        String studyBreakdown = getStudyBreakdown(userId, weekStart, weekEnd);
        String prompt = promptTemplates.weeklySummaryPrompt(
            (int) completed, (int) pending, (int) overdue,
            studyHours.doubleValue(), studyBreakdown);
        return ollamaClient.generate(prompt, false, 0.5);
    }

    private String getStudyBreakdown(Long userId, LocalDate from, LocalDate to) {
        List<StudyLog> logs = userId != null
            ? studyLogRepository.findByUserIdAndLogDateBetween(userId, from, to)
            : studyLogRepository.findAll().stream()
                .filter(s -> !s.getLogDate().isBefore(from) && !s.getLogDate().isAfter(to))
                .collect(Collectors.toList());
        return logs.stream()
            .map(s -> s.getLogDate() + ": " + s.getHours() + "h" + (s.getSubject() != null ? " (" + s.getSubject() + ")" : ""))
            .collect(Collectors.joining("; "));
    }
}
