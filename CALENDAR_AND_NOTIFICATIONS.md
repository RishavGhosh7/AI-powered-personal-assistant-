# Calendar and Notifications Integration Plan

**Overview:** Add Google Calendar integration (OAuth, create/update events from tasks) and real notification delivery via email and web push, plugging into the existing ReminderService and task lifecycle.

---

## Current state

- [PLAN.md](PLAN.md): **ReminderService** finds near-due tasks (5 days, 1 day, same day) and "sends" reminders (currently log/enqueue); **escalateOverdue()** has "optional notification". No delivery channel or calendar is defined.
- Tasks have **dueDate**, **recurring**, **recurrenceRule**; optional **userId** exists for multi-tenant readiness but no User entity or preferences yet.

---

## 1. Google Calendar integration

**Goal:** When tasks are created or updated with a due date (or recurrence), create or update corresponding events in the user's Google Calendar so they appear in the calendar app.

### 1.1 OAuth and user identity

- **User (or UserPreferences) entity:** Minimal fields for this feature: `id`, `email`, `googleRefreshToken` (encrypted or in a secrets store), `googleCalendarId` (optional; default "primary"). If the app stays single-user, one row is enough; otherwise link tasks to `userId` and store tokens per user.
- **Google OAuth 2.0:** Use standard OAuth2 "Authorize with Google" flow: redirect to Google, receive auth code, exchange for access + refresh tokens. Store refresh token; use it to get short-lived access tokens for API calls. Required scope: `https://www.googleapis.com/auth/calendar.events` (create/update/delete events).
- **Backend:** New endpoint(s), e.g. `GET /api/auth/google` (redirect to Google), `GET /api/auth/google/callback` (receive code, exchange, save tokens, redirect to frontend). Optional: `GET /api/auth/me` or `/api/users/me` returning linked-account status.

### 1.2 Calendar sync (tasks to Google)

- **Google Calendar API client:** New service, e.g. `GoogleCalendarService` (or `CalendarSyncService`), that:
  - Takes a Task (or DTO) and creates a Google Calendar event: title = task title, start/end = due date (all-day or time window if you add time later), description = task type/notes, recurrence from RRULE if recurring.
  - Maps RRULE to Google's recurrence format (e.g. `RRULE:FREQ=MONTHLY;BYMONTHDAY=5` is supported).
  - On task update: update the event (Google API supports PATCH by event id); on task delete: delete the event.
- **Event id storage:** Store `googleEventId` on the Task entity (or in a separate `TaskCalendarMapping` table) so updates/deletes target the correct event.
- **When to sync:**
  - **Option A (recommended):** From **TaskService** after create/update/delete: if the user has linked Google (refresh token present), call `GoogleCalendarService.create/update/deleteEvent(task)`.
  - **Option B:** Dedicated scheduled job that reconciles tasks with calendar (more complex; use if you need two-way or retries).
- **Libraries:** Use Google API Client for Java (e.g. `google-api-services-calendar`) with stored refresh token to obtain credentials.

### 1.3 Frontend

- **Settings:** "Connect Google Calendar" button that redirects to backend `/api/auth/google`; after callback, show "Calendar connected" and optionally "Disconnect".
- **Optional:** Toggle per task "Add to calendar" (if you support tasks that are not synced); or sync all tasks with a due date by default.

### 1.4 Configuration

- **application.yml:** `google.client-id`, `google.client-secret`, `google.redirect-uri` (or from env). Do not commit secrets.

---

## 2. Email notifications

**Goal:** When ReminderService decides to send a reminder (5 days, 1 day, same day) or escalate overdue, send an email to the user.

### 2.1 Backend

- **User/contact:** Ensure each "user" has an email (e.g. on User entity or in preferences). For single-user MVP, one configurable email (e.g. `app.notification.email`) is enough.
- **Email sender:** Introduce an **EmailService** (e.g. `notification/EmailService.java`) that sends transactional email. Options:
  - **SMTP:** Spring Mail (`spring-boot-starter-mail`) with `spring.mail.*` config.
  - **Provider:** SendGrid, Mailgun, or AWS SES via their APIs (more reliable for deliverability; use REST clients or SDK).
- **ReminderService change:** When "send reminder" is triggered for a task, call `EmailService.sendReminder(task, userEmail, reminderType)` (e.g. "5 days before", "1 day", "same day", "overdue") and then set the reminder flag. Use a simple HTML/text template (task title, due date, type, link to app if you have a base URL).
- **Async:** Send email asynchronously (e.g. `@Async` or fire-and-forget) so the scheduler is not blocked; handle failures with log and optional retry.

### 2.2 Configuration

- **application.yml:** SMTP host/port/user/password or provider API key (from env). Optional: `app.notification.from-name`, `app.notification.from-address`, `app.base-url` for links in emails.

### 2.3 Frontend

- **Settings:** Field to set/update notification email; optional "Test email" button that calls a backend endpoint to send a test message.

---

## 3. Web push notifications

**Goal:** When a reminder is sent, also send a web push so the user gets a browser notification (and optionally a badge) even when the tab is not focused.

### 3.1 Backend

- **Push subscription storage:** Store per user (or per device) a **push subscription**: endpoint URL, and keys (e.g. `p256dh`, `auth`) from the browser Push API. Entity, e.g. `PushSubscription` (userId, endpoint, p256dhKey, authKey, createdAt) or a JSON blob in UserPreferences.
- **Endpoints:** `POST /api/notifications/push-subscription` (body: subscription object from frontend); `DELETE` to unsubscribe.
- **Sending push:** Use a Java Web Push library (e.g. **web-push**-style APIs or **nl.martijndwars:web-push**) with **VAPID** keys. Generate and store one VAPID key pair per environment; send via the library using the stored subscription (endpoint + keys).
- **ReminderService change:** When sending a reminder, for each user with a push subscription, call `PushNotificationService.send(task, reminderType, subscription)`. Batch or loop over subscriptions; send asynchronously to avoid blocking the scheduler.
- **Payload:** Send a minimal JSON payload (title, body, task id, reminder type) so the frontend can show the notification and optionally open the app/task.

### 3.2 Frontend

- **Permission and subscribe:** On Settings or first load, request notification permission; if granted, use the Push API + service worker to subscribe and POST the subscription to `POST /api/notifications/push-subscription`.
- **Service worker:** Register a service worker that listens for `push` events, parses the payload, and shows `registration.showNotification(title, options)` (with optional click action to focus app or open task URL).
- **VAPID public key:** Backend exposes `GET /api/notifications/vapid-public-key` (or include in app config) so the frontend can pass it to `PushManager.subscribe()`.

### 3.3 Configuration

- **application.yml:** VAPID key pair (private key in env or secret store). Do not expose private key to frontend.

---

## 4. Architecture summary

```mermaid
flowchart LR
  subgraph existing [Existing]
    ReminderScheduler[ReminderScheduler]
    ReminderService[ReminderService]
    TaskService[TaskService]
  end
  subgraph new_services [New Services]
    GoogleCalendarService[GoogleCalendarService]
    EmailService[EmailService]
    PushNotificationService[PushNotificationService]
  end
  subgraph storage [Storage]
    TaskRepo[TaskRepository]
    UserOrPrefs[User / UserPreferences]
    PushSubRepo[PushSubscription]
  end
  ReminderScheduler --> ReminderService
  ReminderService --> EmailService
  ReminderService --> PushNotificationService
  TaskService --> GoogleCalendarService
  GoogleCalendarService --> UserOrPrefs
  EmailService --> UserOrPrefs
  PushNotificationService --> PushSubRepo
  ReminderService --> TaskRepo
```

- **ReminderService** (existing): After determining "send reminder for task X", call **EmailService** and **PushNotificationService**; no change to the core reminder logic (flags, escalation).
- **TaskService** (existing): After create/update/delete of a task with a due date, if user has Google linked, call **GoogleCalendarService** to create/update/delete the calendar event.

---

## 5. Implementation order

1. **User/preferences and email**
   - Add User or UserPreferences entity (id, email, optional googleRefreshToken, googleCalendarId).
   - Add EmailService + config; from ReminderService call EmailService when sending a reminder (single email config for MVP is fine).

2. **Google Calendar**
   - Add Google OAuth endpoints and token storage; GoogleCalendarService; store googleEventId on Task (or mapping table). From TaskService, call calendar sync on create/update/delete. Frontend: "Connect Google" in Settings.

3. **Web push**
   - Generate VAPID keys; add PushSubscription entity and repository; PushNotificationService; endpoint to save subscription and to expose public key. From ReminderService call PushNotificationService. Frontend: service worker, subscribe, POST subscription, handle push event and show notification.

4. **Settings UI**
   - Notification email, "Test email", "Connect Google Calendar", "Enable browser notifications" (subscribe/unsubscribe), and optional per-channel toggles later.

---

## 6. Files to add or extend (reference)

| Area | Backend | Frontend |
|------|---------|----------|
| User / prefs | `model/User.java` or `UserPreferences.java`, repository, optional migration | — |
| Google OAuth | `config/GoogleOAuth2Config`, `controller/AuthController`, `service/GoogleCalendarService` | Settings: Connect/Disconnect button, redirect handling |
| Calendar sync | `GoogleCalendarService` (call from TaskService), Task + `googleEventId` or mapping table | — |
| Email | `service/EmailService`, `notification/` or `mail/` package, ReminderService calls it | Settings: email field, Test button |
| Web push | `service/PushNotificationService`, `model/PushSubscription`, `repository`, `controller/NotificationController`, ReminderService calls it | Service worker, subscribe in Settings, showNotification on push |

---

## 7. Risks and notes

- **Google token expiry:** Refresh tokens can be revoked by the user; handle 401 from Calendar API by clearing stored token and prompting re-connect in UI.
- **Email deliverability:** Use a reputable SMTP or provider (SendGrid/Mailgun/SES) and set SPF/DKIM for your domain to avoid spam.
- **Web push:** HTTPS required; service worker must be same origin or under a supported path. Incognito/subscription loss: re-subscribe on next visit.
- **Privacy:** Store only necessary OAuth tokens and push subscription data; keep VAPID private key server-side only.
