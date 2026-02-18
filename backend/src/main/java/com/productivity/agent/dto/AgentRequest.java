package com.productivity.agent.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentRequest {

    @NotBlank(message = "Message is required")
    private String message;

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
