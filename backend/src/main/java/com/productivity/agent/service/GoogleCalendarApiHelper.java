package com.productivity.agent.service;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.auth.oauth2.BearerToken;
import com.google.api.client.auth.oauth2.ClientParametersAuthentication;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.auth.oauth2.TokenResponse;
import com.google.api.client.auth.oauth2.RefreshTokenRequest;
import com.google.api.client.http.GenericUrl;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.productivity.agent.model.Task;
import com.productivity.agent.model.UserPreferences;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * Low-level Google Calendar API calls using stored refresh token.
 */
@Component
public class GoogleCalendarApiHelper {

    private static final Logger log = LoggerFactory.getLogger(GoogleCalendarApiHelper.class);

    private static final NetHttpTransport HTTP_TRANSPORT;
    private static final GsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();

    static {
        try {
            HTTP_TRANSPORT = GoogleNetHttpTransport.newTrustedTransport();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Value("${google.client-id:}")
    private String clientId;

    @Value("${google.client-secret:}")
    private String clientSecret;

    private Calendar createCalendarClient(UserPreferences prefs) throws Exception {
        TokenResponse response = new RefreshTokenRequest(HTTP_TRANSPORT, JSON_FACTORY,
            new GenericUrl("https://oauth2.googleapis.com/token"), prefs.getGoogleRefreshToken())
            .setClientAuthentication(new ClientParametersAuthentication(clientId, clientSecret))
            .execute();
        Credential credential = new Credential.Builder(BearerToken.authorizationHeaderAccessMethod())
            .setJsonFactory(JSON_FACTORY)
            .setTransport(HTTP_TRANSPORT)
            .setClientAuthentication(new ClientParametersAuthentication(clientId, clientSecret))
            .build();
        credential.setFromTokenResponse(response);
        return new Calendar.Builder(HTTP_TRANSPORT, JSON_FACTORY, credential)
            .setApplicationName("Productivity Agent")
            .build();
    }

    /** Returns the created event id so caller can persist on task. */
    public String createEvent(UserPreferences prefs, Task task) throws Exception {
        Calendar calendar = createCalendarClient(prefs);
        String calendarId = prefs.getGoogleCalendarId() != null && !prefs.getGoogleCalendarId().isBlank()
            ? prefs.getGoogleCalendarId() : "primary";

        Event event = toCalendarEvent(task);
        Event created = calendar.events().insert(calendarId, event).execute();
        log.debug("Created calendar event id={}", created.getId());
        return created.getId();
    }

    public void updateEvent(UserPreferences prefs, Task task) throws Exception {
        if (task.getGoogleEventId() == null || task.getGoogleEventId().isBlank()) {
            createEvent(prefs, task);
            return;
        }
        Calendar calendar = createCalendarClient(prefs);
        String calendarId = prefs.getGoogleCalendarId() != null && !prefs.getGoogleCalendarId().isBlank()
            ? prefs.getGoogleCalendarId() : "primary";

        Event event = toCalendarEvent(task);
        calendar.events().update(calendarId, task.getGoogleEventId(), event).execute();
    }

    public void deleteEvent(UserPreferences prefs, String eventId) throws Exception {
        Calendar calendar = createCalendarClient(prefs);
        String calendarId = prefs.getGoogleCalendarId() != null && !prefs.getGoogleCalendarId().isBlank()
            ? prefs.getGoogleCalendarId() : "primary";
        calendar.events().delete(calendarId, eventId).execute();
    }

    private Event toCalendarEvent(Task task) {
        Event event = new Event();
        event.setSummary(task.getTitle());
        String desc = String.format("Type: %s | Priority: %s", task.getType(), task.getPriority());
        if (task.getNotes() != null && !task.getNotes().isBlank()) {
            desc += "\n" + task.getNotes();
        }
        event.setDescription(desc);

        LocalDate due = task.getDueDate();
        if (due != null) {
            Date startDate = Date.from(due.atStartOfDay(ZoneId.systemDefault()).toInstant());
            EventDateTime start = new EventDateTime().setDate(new com.google.api.client.util.DateTime(startDate));
            event.setStart(start);
            event.setEnd(start);
        }

        if (task.isRecurring() && task.getRecurrenceRule() != null && !task.getRecurrenceRule().isBlank()) {
            List<String> recurrence = Collections.singletonList("RRULE:" + task.getRecurrenceRule());
            event.setRecurrence(recurrence);
        }
        return event;
    }
}
