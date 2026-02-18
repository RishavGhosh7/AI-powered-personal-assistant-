package com.productivity.agent.controller;

import com.productivity.agent.dto.AgentRequest;
import com.productivity.agent.dto.AgentResponse;
import com.productivity.agent.security.CurrentUser;
import com.productivity.agent.service.AgentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/chat")
    public ResponseEntity<AgentResponse> chat(@Valid @RequestBody AgentRequest request) {
        Long userId = CurrentUser.requireId();
        return ResponseEntity.ok(agentService.process(request, userId));
    }
}
