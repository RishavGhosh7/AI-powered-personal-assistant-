package com.productivity.agent.controller;

import com.productivity.agent.model.UserPreferences;
import com.productivity.agent.repository.UserPreferencesRepository;
import com.productivity.agent.security.CurrentUser;
import com.productivity.agent.service.EmailService;
import com.productivity.agent.service.GoogleOAuth2Service;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final UserPreferencesRepository userPreferencesRepository;
    private final EmailService emailService;
    private final GoogleOAuth2Service googleOAuth2Service;
    private final com.productivity.agent.service.ActivityService activityService;

    public SettingsController(UserPreferencesRepository userPreferencesRepository, EmailService emailService,
                              GoogleOAuth2Service googleOAuth2Service,
                              com.productivity.agent.service.ActivityService activityService) {
        this.userPreferencesRepository = userPreferencesRepository;
        this.emailService = emailService;
        this.googleOAuth2Service = googleOAuth2Service;
        this.activityService = activityService;
    }

    @GetMapping("/preferences")
    public ResponseEntity<Map<String, Object>> getPreferences() {
        Long userId = CurrentUser.requireId();
        activityService.record(userId, com.productivity.agent.model.UserActivity.SETTINGS_VIEWED, null);
        return userPreferencesRepository.findByUserId(userId)
            .map(p -> ResponseEntity.ok(Map.<String, Object>of(
                "email", p.getEmail() != null ? p.getEmail() : "",
                "notificationEmail", p.getNotificationEmail() != null ? p.getNotificationEmail() : "",
                "calendarConnected", p.getGoogleRefreshToken() != null && !p.getGoogleRefreshToken().isBlank(),
                "googleOAuthConfigured", googleOAuth2Service.isConfigured())))
            .orElse(ResponseEntity.ok(Map.of(
                "email", "",
                "notificationEmail", "",
                "calendarConnected", false,
                "googleOAuthConfigured", googleOAuth2Service.isConfigured())));
    }

    @PutMapping("/preferences")
    public ResponseEntity<Map<String, Object>> updatePreferences(@RequestBody Map<String, String> body) {
        Long userId = CurrentUser.requireId();
        UserPreferences prefs = userPreferencesRepository.findByUserId(userId)
            .orElseGet(() -> {
                UserPreferences p = new UserPreferences();
                p.setUserId(userId);
                return userPreferencesRepository.save(p);
            });
        if (body.containsKey("email")) prefs.setEmail(body.get("email"));
        if (body.containsKey("notificationEmail")) prefs.setNotificationEmail(body.get("notificationEmail"));
        userPreferencesRepository.save(prefs);
        activityService.record(userId, com.productivity.agent.model.UserActivity.PREFERENCES_UPDATED, null);
        return getPreferences();
    }

    @PostMapping("/test-email")
    public ResponseEntity<Void> sendTestEmail() {
        Long userId = CurrentUser.requireId();
        String to = userPreferencesRepository.findByUserId(userId)
            .map(p -> p.getNotificationEmail() != null ? p.getNotificationEmail() : p.getEmail())
            .orElse(null);
        if (to == null || to.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        com.productivity.agent.model.Task stub = new com.productivity.agent.model.Task();
        stub.setId(0L);
        stub.setTitle("Test reminder");
        stub.setType(com.productivity.agent.model.TaskType.TODO);
        stub.setDueDate(java.time.LocalDate.now());
        emailService.sendReminder(stub, to, "test");
        return ResponseEntity.noContent().build();
    }
}
