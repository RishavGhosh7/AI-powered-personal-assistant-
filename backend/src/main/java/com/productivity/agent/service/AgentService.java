package com.productivity.agent.service;

import com.productivity.agent.ai.IntentClassifier;
import com.productivity.agent.ai.OllamaClient;
import com.productivity.agent.ai.PromptTemplates;
import com.productivity.agent.dto.*;
import com.productivity.agent.model.Task;
import com.productivity.agent.ai.StructuredTaskParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AgentService {

    private static final Logger log = LoggerFactory.getLogger(AgentService.class);

    private final IntentClassifier intentClassifier;
    private final StructuredTaskParser structuredTaskParser;
    private final TaskService taskService;
    private final AnalyticsService analyticsService;
    private final PromptTemplates promptTemplates;
    private final OllamaClient ollamaClient;
    private final com.productivity.agent.service.ActivityService activityService;

    public AgentService(IntentClassifier intentClassifier, StructuredTaskParser structuredTaskParser,
                        TaskService taskService, AnalyticsService analyticsService,
                        PromptTemplates promptTemplates, OllamaClient ollamaClient,
                        com.productivity.agent.service.ActivityService activityService) {
        this.intentClassifier = intentClassifier;
        this.structuredTaskParser = structuredTaskParser;
        this.taskService = taskService;
        this.analyticsService = analyticsService;
        this.promptTemplates = promptTemplates;
        this.ollamaClient = ollamaClient;
        this.activityService = activityService;
    }

    public AgentResponse process(AgentRequest request, Long userId) {
        activityService.record(userId, com.productivity.agent.model.UserActivity.CHAT_OPENED, null);
        String input = request.getMessage().trim();
        String intent;
        try {
            intent = intentClassifier.classify(input);
        } catch (Exception e) {
            log.warn("Intent classification failed: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Chat needs Ollama. Start Ollama, then run: ollama pull mistral", e);
        }

        try {
            return switch (intent) {
                case "create" -> handleCreate(input, userId);
                case "update" -> handleUpdate(input);
                case "delete" -> handleDelete(input);
                case "plan" -> handlePlan(input, userId);
                case "log_study" -> handleLogStudy(input);
                default -> handleQuery(input, userId);
            };
        } catch (Exception e) {
            log.warn("Agent processing failed: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Chat failed. Ensure Ollama is running and run: ollama pull mistral", e);
        }
    }

    private AgentResponse handleCreate(String input, Long userId) {
        var extracted = structuredTaskParser.parse(input);
        if (extracted.isEmpty()) {
            return AgentResponse.builder()
                .intent("create")
                .clarificationMessage("Could not extract task. Please provide a title and type.")
                .build();
        }
        ExtractedTaskDto dto = extracted.get();
        if (dto.isNeedsClarification()) {
            return AgentResponse.builder()
                .intent("create")
                .clarificationMessage(dto.getClarificationMessage())
                .build();
        }
        TaskRequest taskRequest = new TaskRequest();
        taskRequest.setTitle(dto.getTitle());
        taskRequest.setType(dto.getType());
        taskRequest.setDueDate(dto.getDueDate());
        taskRequest.setRecurring(dto.getRecurring() != null && dto.getRecurring());
        taskRequest.setRecurrenceRule(dto.getRecurrenceRule());
        taskRequest.setPriority(dto.getPriority() != null ? dto.getPriority() : com.productivity.agent.model.TaskPriority.MEDIUM);
        taskRequest.setNotes(dto.getNotes());
        TaskResponse created = taskService.create(taskRequest, userId);
        return AgentResponse.builder()
            .intent("create")
            .extractedTask(created)
            .summary("Created task: " + created.getTitle())
            .build();
    }

    private AgentResponse handleUpdate(String input) {
        return AgentResponse.builder()
            .intent("update")
            .clarificationMessage("Update by ID is not yet supported via chat. Please use the task list to edit.")
            .build();
    }

    private AgentResponse handleDelete(String input) {
        return AgentResponse.builder()
            .intent("delete")
            .clarificationMessage("Delete by ID is not yet supported via chat. Please use the task list.")
            .build();
    }

    private AgentResponse handleQuery(String input, Long userId) {
        LocalDate now = LocalDate.now();
        List<TaskResponse> tasks = taskService.list(userId, null, null, now, now.plusDays(7));
        String summary = tasks.isEmpty()
            ? "No upcoming tasks in the next 7 days."
            : "Upcoming: " + tasks.stream().map(TaskResponse::getTitle).collect(Collectors.joining(", "));
        return AgentResponse.builder()
            .intent("query")
            .summary(summary)
            .build();
    }

    private AgentResponse handlePlan(String input, Long userId) {
        LocalDate now = LocalDate.now();
        List<Task> tasks = taskService.findDueInRange(userId, now, now.plusDays(7));
        List<String> summaries = tasks.stream()
            .map(t -> t.getTitle() + " (" + t.getDueDate() + ")")
            .collect(Collectors.toList());
        if (summaries.isEmpty()) {
            return AgentResponse.builder()
                .intent("plan")
                .summary("No tasks in the next 7 days to plan.")
                .build();
        }
        String prompt = promptTemplates.scheduleOptimizationPrompt(summaries);
        String plan = ollamaClient.generate(prompt, false, 0.5);
        return AgentResponse.builder()
            .intent("plan")
            .summary(plan)
            .build();
    }

    private AgentResponse handleLogStudy(String input) {
        return AgentResponse.builder()
            .intent("log_study")
            .clarificationMessage("Please log study hours via the Study page or say e.g. 'Log 3 hours study for Monday' (parsing can be added).")
            .build();
    }
}
