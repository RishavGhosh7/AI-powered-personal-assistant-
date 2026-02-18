package com.productivity.agent.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.productivity.agent.dto.ExtractedTaskDto;
import com.productivity.agent.model.TaskPriority;
import com.productivity.agent.model.TaskType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class StructuredTaskParser {

    private static final Logger log = LoggerFactory.getLogger(StructuredTaskParser.class);

    private static final Pattern JSON_BLOCK = Pattern.compile("\\{[^{}]*(?:\\{[^{}]*\\}[^{}]*)*\\}", Pattern.DOTALL);

    private final OllamaClient ollamaClient;
    private final PromptTemplates promptTemplates;
    private final ObjectMapper objectMapper;

    public StructuredTaskParser(OllamaClient ollamaClient, PromptTemplates promptTemplates, ObjectMapper objectMapper) {
        this.ollamaClient = ollamaClient;
        this.promptTemplates = promptTemplates;
        this.objectMapper = objectMapper;
    }

    public Optional<ExtractedTaskDto> parse(String userMessage) {
        String prompt = promptTemplates.structuredExtractionPrompt(userMessage);
        String response = ollamaClient.generate(prompt, false, 0);
        return parseResponse(response);
    }

    private Optional<ExtractedTaskDto> parseResponse(String response) {
        if (response == null || response.isBlank()) {
            return Optional.of(ExtractedTaskDto.builder()
                .needsClarification(true)
                .clarificationMessage("Could not understand the task. Please provide title and type.")
                .build());
        }
        String json = extractJson(response);
        if (json == null) {
            return Optional.of(ExtractedTaskDto.builder()
                .needsClarification(true)
                .clarificationMessage("Could not extract task details. Please try again with a clear title and type.")
                .build());
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            if (root.has("needsClarification") && root.get("needsClarification").asBoolean()) {
                return Optional.of(ExtractedTaskDto.builder()
                    .needsClarification(true)
                    .clarificationMessage(root.has("clarificationMessage") ? root.get("clarificationMessage").asText() : "Please clarify.")
                    .build());
            }
            String title = root.has("title") ? root.get("title").asText().trim() : null;
            if (title == null || title.isEmpty()) {
                return Optional.of(ExtractedTaskDto.builder()
                    .needsClarification(true)
                    .clarificationMessage("What should the task title be?")
                    .build());
            }
            TaskType type = parseType(root.path("type").asText(null));
            if (type == null) {
                return Optional.of(ExtractedTaskDto.builder()
                    .needsClarification(true)
                    .clarificationMessage("Please specify task type: BILL, SUBSCRIPTION, ASSIGNMENT, STUDY, or TODO.")
                    .build());
            }
            LocalDate dueDate = null;
            if (root.has("dueDate") && !root.get("dueDate").isNull()) {
                String dateStr = root.get("dueDate").asText().trim();
                if (!dateStr.isEmpty()) {
                    try {
                        dueDate = LocalDate.parse(dateStr);
                    } catch (DateTimeParseException e) {
                        log.debug("Invalid dueDate from LLM: {}", dateStr);
                    }
                }
            }
            boolean recurring = root.has("recurring") && root.get("recurring").asBoolean(false);
            String recurrenceRule = root.has("recurrenceRule") && !root.get("recurrenceRule").isNull() ? root.get("recurrenceRule").asText(null) : null;
            TaskPriority priority = parsePriority(root.path("priority").asText("MEDIUM"));
            String notes = root.has("notes") && !root.get("notes").isNull() ? root.get("notes").asText(null) : null;

            return Optional.of(ExtractedTaskDto.builder()
                .title(title)
                .type(type)
                .dueDate(dueDate)
                .recurring(recurring)
                .recurrenceRule(recurrenceRule)
                .priority(priority != null ? priority : TaskPriority.MEDIUM)
                .notes(notes)
                .needsClarification(false)
                .build());
        } catch (Exception e) {
            log.warn("Failed to parse LLM task JSON: {}", e.getMessage());
            return Optional.of(ExtractedTaskDto.builder()
                .needsClarification(true)
                .clarificationMessage("Could not parse task. Please provide title and type clearly.")
                .build());
        }
    }

    private String extractJson(String text) {
        Matcher m = JSON_BLOCK.matcher(text);
        if (m.find()) {
            return m.group();
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        return null;
    }

    private TaskType parseType(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return TaskType.valueOf(value.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private TaskPriority parsePriority(String value) {
        if (value == null || value.isBlank()) return TaskPriority.MEDIUM;
        try {
            return TaskPriority.valueOf(value.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            return TaskPriority.MEDIUM;
        }
    }
}
