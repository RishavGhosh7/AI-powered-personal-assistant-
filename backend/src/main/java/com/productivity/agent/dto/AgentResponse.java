package com.productivity.agent.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentResponse {

    private String intent;
    private TaskResponse extractedTask;
    private String summary;
    private String clarificationMessage;
    private List<String> suggestions;

    public static AgentResponseBuilder builder() {
        return new AgentResponseBuilder();
    }

    public String getIntent() { return intent; }
    public void setIntent(String intent) { this.intent = intent; }
    public TaskResponse getExtractedTask() { return extractedTask; }
    public void setExtractedTask(TaskResponse extractedTask) { this.extractedTask = extractedTask; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getClarificationMessage() { return clarificationMessage; }
    public void setClarificationMessage(String clarificationMessage) { this.clarificationMessage = clarificationMessage; }
    public List<String> getSuggestions() { return suggestions; }
    public void setSuggestions(List<String> suggestions) { this.suggestions = suggestions; }

    public static class AgentResponseBuilder {
        private final AgentResponse r = new AgentResponse();
        public AgentResponseBuilder intent(String x) { r.setIntent(x); return this; }
        public AgentResponseBuilder extractedTask(TaskResponse x) { r.setExtractedTask(x); return this; }
        public AgentResponseBuilder summary(String x) { r.setSummary(x); return this; }
        public AgentResponseBuilder clarificationMessage(String x) { r.setClarificationMessage(x); return this; }
        public AgentResponseBuilder suggestions(List<String> x) { r.setSuggestions(x); return this; }
        public AgentResponse build() { return r; }
    }
}
