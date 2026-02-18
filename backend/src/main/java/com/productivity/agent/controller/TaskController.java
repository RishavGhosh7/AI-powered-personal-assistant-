package com.productivity.agent.controller;

import com.productivity.agent.dto.TaskRequest;
import com.productivity.agent.dto.TaskResponse;
import com.productivity.agent.model.TaskStatus;
import com.productivity.agent.model.TaskType;
import com.productivity.agent.security.CurrentUser;
import com.productivity.agent.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> create(@Valid @RequestBody TaskRequest request) {
        Long userId = CurrentUser.requireId();
        return ResponseEntity.ok(taskService.create(request, userId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> update(@PathVariable Long id, @Valid @RequestBody TaskRequest request) {
        Long userId = CurrentUser.requireId();
        return ResponseEntity.ok(taskService.update(id, request, userId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Long userId = CurrentUser.requireId();
        taskService.delete(id, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> getById(@PathVariable Long id) {
        Long userId = CurrentUser.requireId();
        return ResponseEntity.ok(taskService.getById(id, userId));
    }

    @PatchMapping("/{id}/duration")
    public ResponseEntity<TaskResponse> addDuration(@PathVariable Long id, @RequestBody java.util.Map<String, Integer> body) {
        Long userId = CurrentUser.requireId();
        int minutes = body != null && body.containsKey("addMinutes") ? body.get("addMinutes") : 0;
        if (minutes < 0) minutes = 0;
        return ResponseEntity.ok(taskService.addDuration(id, userId, minutes));
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> list(
        @RequestParam(required = false) TaskStatus status,
        @RequestParam(required = false) TaskType type,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        Long userId = CurrentUser.requireId();
        return ResponseEntity.ok(taskService.list(userId, status, type, from, to));
    }
}
