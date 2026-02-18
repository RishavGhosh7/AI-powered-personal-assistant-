package com.productivity.agent.service;

import com.productivity.agent.model.Task;
import com.productivity.agent.repository.TaskRepository;
import com.productivity.agent.repository.UserPreferencesRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Syncs tasks to Google Calendar when user has linked account.
 * No-op when Google client id or refresh token is not configured.
 */
@Service
public class GoogleCalendarService {

    private static final Logger log = LoggerFactory.getLogger(GoogleCalendarService.class);

    @Value("${google.client-id:}")
    private String googleClientId;

    private final UserPreferencesRepository userPreferencesRepository;
    private final GoogleCalendarApiHelper googleCalendarApiHelper;
    private final TaskRepository taskRepository;

    public GoogleCalendarService(UserPreferencesRepository userPreferencesRepository,
                                 GoogleCalendarApiHelper googleCalendarApiHelper,
                                 TaskRepository taskRepository) {
        this.userPreferencesRepository = userPreferencesRepository;
        this.googleCalendarApiHelper = googleCalendarApiHelper;
        this.taskRepository = taskRepository;
    }

    public void syncTaskToCalendar(Task task) {
        if (googleClientId == null || googleClientId.isBlank()) return;
        if (task.getUserId() == null) return;
        Optional<com.productivity.agent.model.UserPreferences> prefs = userPreferencesRepository.findByUserId(task.getUserId());
        if (prefs.isEmpty() || prefs.get().getGoogleRefreshToken() == null || prefs.get().getGoogleRefreshToken().isBlank()) {
            return;
        }
        try {
            if (task.getGoogleEventId() != null) {
                googleCalendarApiHelper.updateEvent(prefs.get(), task);
            } else {
                String eventId = googleCalendarApiHelper.createEvent(prefs.get(), task);
                if (eventId != null) {
                    task.setGoogleEventId(eventId);
                    taskRepository.save(task);
                }
            }
        } catch (Exception e) {
            log.warn("Google Calendar sync failed: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public void deleteEvent(String googleEventId, Long userId) {
        if (googleEventId == null || googleEventId.isBlank()) return;
        Optional<com.productivity.agent.model.UserPreferences> prefs = userId != null
            ? userPreferencesRepository.findByUserId(userId)
            : userPreferencesRepository.findFirstByOrderByIdAsc();
        if (prefs.isEmpty()) return;
        try {
            googleCalendarApiHelper.deleteEvent(prefs.get(), googleEventId);
        } catch (Exception e) {
            log.warn("Google Calendar delete failed: {}", e.getMessage());
        }
    }
}
