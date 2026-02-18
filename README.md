# AI Personal Productivity Agent

Spring Boot backend + React (Vite) frontend with Ollama/Mistral, task management, reminders, study logging, and calendar/notifications integration.

## Quick start

### Backend (with Docker)

1. Copy `.env.example` to `.env` and adjust if needed.
2. Start stack: `docker-compose up -d`
3. Pull Mistral for Ollama: `docker exec -it <ollama_container_name> ollama pull mistral`
4. Backend: http://localhost:8080

### Frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend: http://localhost:5173 (set `VITE_API_BASE_URL=http://localhost:8080` in `frontend/.env`).

### Backend only (local Java)

- PostgreSQL and Redis must be running (e.g. via Docker or local install).
- Optional: run Ollama locally and `ollama pull mistral`.
- `cd backend && mvn spring-boot:run`

Use `JPA_DDL_AUTO=update` for first run to create tables; use `validate` in production.

## Features

- **Tasks:** CRUD, types (BILL, SUBSCRIPTION, ASSIGNMENT, STUDY, TODO), due dates, recurrence (RRULE), reminders (5 days, 1 day, same day), overdue escalation.
- **Agent chat:** Natural language → create task, query, or plan (Ollama/Mistral).
- **Study log:** Log hours per day; weekly productivity summary (AI).
- **Calendar:** Connect Google Calendar (OAuth); tasks with due dates sync as events.
- **Notifications:** Email reminders (SMTP) and web push (VAPID). Configure in Settings.

## API summary

| Method | Path | Description |
|--------|------|-------------|
| POST | /api/tasks | Create task |
| PUT | /api/tasks/{id} | Update task |
| DELETE | /api/tasks/{id} | Delete task |
| GET | /api/tasks, /api/tasks/{id} | List / get task |
| POST | /api/agent/chat | NL agent (create/query/plan) |
| POST | /api/analytics/study | Log study |
| GET | /api/analytics/study, /api/analytics/summary | Study logs, weekly summary |
| GET | /api/auth/google | Redirect to Google OAuth |
| GET | /api/auth/me | Calendar/email status |
| GET | /api/notifications/vapid-public-key | Web push public key |
| POST | /api/notifications/push-subscription | Save push subscription |
| GET/PUT | /api/settings/preferences | User preferences |

See `PLAN.md` and `CALENDAR_AND_NOTIFICATIONS.md` for full design.
