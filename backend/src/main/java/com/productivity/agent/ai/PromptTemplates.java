package com.productivity.agent.ai;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class PromptTemplates {

    private static final String INTENT_LIST = "create, update, delete, query, plan, log_study";

    public String intentClassificationPrompt(String userMessage) {
        return "You are an intent classifier for a productivity app. " +
            "Given the user message, respond with exactly one line: intent: <value>\n" +
            "Allowed intents: " + INTENT_LIST + "\n" +
            "User message: " + userMessage + "\n" +
            "Reply with only: intent: <one of the allowed intents>";
    }

    public String structuredExtractionPrompt(String userMessage) {
        return "Extract task details from the user message. Return ONLY valid JSON with no other text, using this exact structure:\n" +
            "{\"title\": \"string\", \"type\": \"BILL|SUBSCRIPTION|ASSIGNMENT|STUDY|TODO\", \"dueDate\": \"YYYY-MM-DD or null\", " +
            "\"recurring\": boolean, \"recurrenceRule\": \"RRULE string or null\", \"priority\": \"LOW|MEDIUM|HIGH|CRITICAL\", \"notes\": \"string or null\"}\n" +
            "Rules: Use only the allowed type and priority values. Do not invent dates; if no date is mentioned use null for dueDate. " +
            "If you cannot extract a clear title and type, return: {\"needsClarification\": true, \"clarificationMessage\": \"your question\"}\n" +
            "User message: " + userMessage;
    }

    public String scheduleOptimizationPrompt(List<String> taskSummaries) {
        String tasks = String.join("\n", taskSummaries);
        return "Given these tasks and a limit of 6 study/work hours per day, suggest a weekly distribution (which tasks on which days). " +
            "Reply with a short bullet list.\nTasks:\n" + tasks;
    }

    public String weeklySummaryPrompt(int completedCount, int pendingCount, int overdueCount, double studyHours, String studyBreakdown) {
        return "Write a short weekly productivity summary (2-4 bullet points or short paragraphs) based on:\n" +
            "- Completed tasks: " + completedCount + "\n" +
            "- Pending tasks: " + pendingCount + "\n" +
            "- Overdue/missed: " + overdueCount + "\n" +
            "- Total study hours: " + studyHours + "\n" +
            "- Study breakdown: " + studyBreakdown + "\n" +
            "Be encouraging and actionable. No markdown, plain text.";
    }
}
