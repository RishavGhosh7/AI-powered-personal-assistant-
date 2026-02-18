package com.productivity.agent.controller;

import com.productivity.agent.dto.StudyLogRequest;
import com.productivity.agent.dto.StudyLogResponse;
import com.productivity.agent.security.CurrentUser;
import com.productivity.agent.service.AnalyticsService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @PostMapping("/study")
    public ResponseEntity<StudyLogResponse> logStudy(@Valid @RequestBody StudyLogRequest request) {
        Long userId = CurrentUser.requireId();
        return ResponseEntity.ok(analyticsService.logStudy(request, userId));
    }

    @GetMapping("/study")
    public ResponseEntity<List<StudyLogResponse>> getStudyLogs(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        Long userId = CurrentUser.requireId();
        return ResponseEntity.ok(analyticsService.getStudyLogs(from, to, userId));
    }

    @GetMapping("/summary")
    public ResponseEntity<String> getSummary(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week) {
        Long userId = CurrentUser.requireId();
        LocalDate weekStart = week != null ? week : LocalDate.now().with(java.time.DayOfWeek.MONDAY);
        return ResponseEntity.ok(analyticsService.getProductivitySummary(userId, weekStart));
    }
}
