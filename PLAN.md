# AI-Powered Personal Productivity Agent — Implementation Plan

**Overview:** Design and implement a Spring Boot 3.x backend and a React (Vite + JavaScript) frontend for an AI-powered Personal Productivity Agent with Ollama/Mistral integration, task/study management, reminder engine, and Docker deployment.

---

## Architecture Overview

```mermaid
flowchart TB
  subgraph clients [Clients]
    REST[REST API]
  end
  subgraph controllers [Controller Layer]
    TaskController[TaskController]
    AgentController[AgentController]
    AnalyticsController[AnalyticsController]
  end
  subgraph services [Service Layer]
    TaskService[TaskService]
    AgentService[AgentService]
    ReminderService[ReminderService]
    AnalyticsService[AnalyticsService]
  end
  subgraph ai [AI Package]
    OllamaClient[OllamaClient]
    IntentClassifier[IntentClassifier]
    StructuredTaskParser[StructuredTaskParser]
  end
  subgraph persistence [Persistence]
    TaskRepo[TaskRepository]
    StudyLogRepo[StudyLogRepository]
    PostgreSQL[(PostgreSQL)]
    Redis[(Redis)]
  end
  subgraph schedulers [Schedulers]
    ReminderScheduler[ReminderScheduler]
    WeeklySummaryScheduler[WeeklySummaryScheduler]
  end
  REST --> TaskController
  REST --> AgentController
  REST --> AnalyticsController
  TaskController --> TaskService
  AgentController --> AgentService
  AnalyticsController --> AnalyticsService
  AgentService --> IntentClassifier
  AgentService --> StructuredTaskParser
  IntentClassifier --> OllamaClient
  StructuredTaskParser --> OllamaClient
  TaskService --> TaskRepo
  TaskService --> StudyLogRepo
  ReminderService --> TaskRepo
  ReminderService --> Redis
  TaskRepo --> PostgreSQL
  StudyLogRepo --> PostgreSQL
  ReminderScheduler --> ReminderService
  WeeklySummaryScheduler --> AnalyticsService
```

---

## 1. Project Bootstrap

### 1.1 pom.xml

- **Parent:** `spring-boot-starter-parent` 3.2.x (or latest 3.x)
- **Java:** 17
- **Dependencies:**
  - `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`
  - `spring-boot-starter-data-redis`
  - `postgresql` (runtime)
  - `lombok` (optional, scope provided)
  - `spring-boot-starter-test`
- **Build:** `spring-boot-maven-plugin`

### 1.2 application.yml (src/main/resources/application.yml)

- **Server:** port (e.g. 8080)
- **Spring Data JPA:** dialect, ddl-auto (validate for prod), show-sql (dev only)
- **Datasource:** url, username, password from env (e.g. `SPRING_DATASOURCE_*`)
- **Redis:** host, port, timeout; optional connection pool
- **Custom:**
  - `ollama.base-url` (default `http://localhost:11434`)
  - `ollama.model` (default `mistral`)
  - `ollama.timeout-seconds`
  - `reminder.check-interval-cron` (e.g. every 5 min)
  - `reminder.max-study-hours-per-day` (6)
  - `weekly-summary.cron` (e.g. Sunday 20:00)
- **Logging:** pattern, level (INFO root; DEBUG for `com.productivity.agent` in dev)

### 1.3 Folder structure

Create the full package tree under `src/main/java/com/productivity/agent/` as specified: `config/`, `controller/`, `service/`, `repository/`, `model/`, `dto/`, `scheduler/`, `ai/`, `exception/`. Add `src/main/resources/` for `application.yml`.

---

## 2. Domain & Persistence

### 2.1 Enums

- **TaskType:** `BILL`, `SUBSCRIPTION`, `ASSIGNMENT`, `STUDY`, `TODO`
- **TaskPriority:** `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`
- **TaskStatus:** `PENDING`, `IN_PROGRESS`, `COMPLETED`, `OVERDUE`, `CANCELLED`

### 2.2 model/Task.java

- **JPA entity:** id (UUID or Long), title, type (TaskType), status (TaskStatus), priority (TaskPriority)
- **Dates:** dueDate (LocalDate), createdAt, updatedAt
- **Recurring:** recurring (boolean), recurrenceRule (String, RRULE)
- **Reminders:** reminderSent5Days, reminderSent1Day, reminderSentSameDay (booleans or timestamps)
- **Metadata:** userId (for multi-tenant readiness), notes
- **Indexes:** dueDate, status, type, userId

### 2.3 model/StudyLog.java

- id, userId, logDate (LocalDate), hours (BigDecimal or double), subject/category (optional), createdAt
- **Constraint:** unique (userId, logDate) or allow multiple entries per day depending on product choice (plan: one row per user per day with total hours)

### 2.4 Repositories

- **TaskRepository:** JpaRepository&lt;Task, Long&gt;. Custom queries: `findByDueDateBetweenAndStatus`, `findOverdueTasks`, `findByUserIdAndStatus`, `findByRecurringTrue` (for recurrence expansion if needed).
- **StudyLogRepository:** JpaRepository&lt;StudyLog, Long&gt;. Queries: `findByUserIdAndLogDateBetween`, `findByUserIdOrderByLogDateDesc`.

---

## 3. DTOs & Validation

- **TaskRequest:** title (NotBlank), type, dueDate (optional for recurring), recurring, recurrenceRule, priority; @Valid in controller.
- **TaskResponse:** id, title, type, status, priority, dueDate, recurring, recurrenceRule, reminder flags, createdAt.
- **AgentRequest:** single field `message` or `input` (NotBlank).
- **AgentResponse:** intent, extractedTask (optional JSON or DTO), summary (for query/summary intents), suggestions.
- **StudyLogRequest / StudyLogResponse:** date, hours (Min/Max), optional subject.
- Use **@JsonInclude(NON_NULL)** and builder pattern (Lombok) where helpful.

---

## 4. AI Package

### 4.1 ai/OllamaClient.java

- **RestClient** (Spring 6) or **RestTemplate** with connection/read timeouts from config.
- **Method:** `generate(String prompt, boolean stream)` → POST to `{baseUrl}/api/generate` with body `{ "model": "mistral", "prompt": prompt, "stream": false }`.
- Parse response JSON (e.g. `response` field for generated text); return trimmed string.
- **Error handling:** catch `HttpClientErrorException` / `ResourceAccessException`; map to custom exception or return optional; log errors.
- **No business logic:** only HTTP and JSON parsing.

### 4.2 ai/PromptTemplates.java

- Static or bean with methods returning prompt strings:
  - **Intent classification:** system + user template; list of intents (create, update, delete, query, plan, log_study); output format "intent: &lt;value&gt;".
  - **Structured extraction:** instructions for JSON schema (task title, type, dueDate, recurring, recurrenceRule, priority); "no hallucinated dates", "return only valid JSON".
  - **Schedule optimization:** input = list of tasks; output = suggested distribution, max 6 h/day.
  - **Weekly summary:** input = completed/pending/missed/study data; output = productivity insights (bullet points or short paragraphs).
- Prompts should enforce output format (e.g. JSON only, or intent: X).

### 4.3 ai/IntentClassifier.java

- Uses **OllamaClient** with **temperature=0** (add `temperature` to Ollama request body when supported; Ollama supports it).
- Calls **PromptTemplates.intentClassificationPrompt(userMessage)**.
- Parse response to extract single intent (create, update, delete, query, plan, log_study); fallback to "query" on parse failure.
- Return enum or string; used by **AgentService**.

### 4.4 ai/StructuredTaskParser.java

- Uses **OllamaClient** with **temperature=0**.
- Prompt from **PromptTemplates** for structured task JSON; optionally include "if required fields missing, return JSON with clarification request".
- Parse response: try **Jackson ObjectMapper** into a DTO matching the required JSON shape; validate required fields (title, type).
- **No hallucinated dates:** if dueDate is empty or invalid, leave blank or set clarification flag.
- Return internal DTO (e.g. **ExtractedTaskDto**) or Optional; AgentService maps to **TaskRequest** or returns clarification message.

### 4.5 Ollama API detail

- Ollama generate API supports **temperature** in request body. Use `temperature: 0` for classification and extraction, `temperature: 0.5` for summaries in **AnalyticsService** or a dedicated summary method in OllamaClient/PromptTemplates.

---

## 5. Service Layer (Skeletons & Responsibilities)

### 5.1 TaskService

- **create(TaskRequest), update(id, TaskRequest), delete(id), getById(id), list(filters).**
- Map TaskRequest → Task; set status PENDING; compute next due for recurring (or persist rule only and compute on read/scheduler).
- **Business rules:** validate recurrenceRule format (basic RRULE check); no logic in controller.
- **Log:** create/update/delete at INFO.

### 5.2 ReminderService

- **checkAndSendReminders():** find tasks due in 5 days, 1 day, same day; filter by reminder flags not yet set; "send" (log or enqueue) and set flags.
- **escalateOverdue():** find status PENDING with dueDate &lt; today; set status OVERDUE; optional notification.
- Use **TaskRepository** custom queries; optional **Redis** for idempotency (e.g. "reminder:taskId:5d" key) or rate limiting.

### 5.3 AgentService

- **process(AgentRequest):** call **IntentClassifier.classify(input)**; switch on intent:
  - **create:** StructuredTaskParser.parse(input) → validate → TaskService.create.
  - **update/delete:** parse entity id + fields from message (or second LLM call) → TaskService.update/delete.
  - **query:** fetch relevant tasks (e.g. TaskService.list with simple filters or semantic search later); optionally summarize with Ollama (temperature=0.5).
  - **plan:** fetch overlapping tasks; call schedule optimization prompt → return suggested plan.
  - **log_study:** parse date + hours from message → AnalyticsService or StudyLog service to persist.
- Return **AgentResponse** with intent, created/updated task summary, or clarification message.

### 5.4 AnalyticsService

- **logStudy(StudyLogRequest), getWeeklyStudyHours(userId, from, to), getProductivitySummary(userId, week).**
- **Weekly summary:** gather completed tasks, pending, missed (overdue), study hours for the week; call Ollama with **PromptTemplates.weeklySummaryPrompt(...)** (temperature=0.5); return insights string in **AgentResponse** or dedicated DTO.

### 5.5 Study log persistence

- Either **StudyLogRepository** used by AnalyticsService or a small **StudyLogService** that AnalyticsService calls; both acceptable. Plan: **AnalyticsService** uses **StudyLogRepository** for study logs and **TaskRepository** for task stats.

---

## 6. Schedulers

### 6.1 config/SchedulerConfig.java

- **@EnableScheduling.** Optional: thread pool size for schedulers via `TaskScheduler` bean.

### 6.2 scheduler/ReminderScheduler.java

- **@Scheduled(cron = "${reminder.check-interval-cron:0 */5 * * * *}")** (every 5 min).
- Invoke **ReminderService.checkAndSendReminders()** and **ReminderService.escalateOverdue()**.
- Log start/end and any errors; catch exceptions so one run does not break the scheduler.

### 6.3 scheduler/WeeklySummaryScheduler.java

- **@Scheduled(cron = "${weekly-summary.cron:0 0 20 * * SUN}")** (e.g. Sunday 20:00).
- For each user (or single default user): call **AnalyticsService.getProductivitySummary** and store or send (e.g. log, Redis, or email stub); avoid calling Ollama for all users in one thread if scale grows (async per user).

---

## 7. Controllers

- **TaskController:** POST /api/tasks (create), PUT /api/tasks/{id}, DELETE /api/tasks/{id}, GET /api/tasks/{id}, GET /api/tasks (query params: status, type, from, to). All delegate to **TaskService**; use @Valid for request bodies.
- **AgentController:** POST /api/agent/chat (or /api/agent/process) with **AgentRequest** → **AgentService.process** → **AgentResponse**.
- **AnalyticsController:** POST /api/analytics/study (log study), GET /api/analytics/study (weekly), GET /api/analytics/summary (weekly productivity summary). Thin layer; validation and logic in services.

---

## 8. Exception Handling

- **exception/GlobalExceptionHandler.java:** @RestControllerAdvice. Handle:
  - **MethodArgumentNotValidException** → 400 + field errors.
  - **Entity not found** (e.g. TaskNotFoundException) → 404.
  - **Ollama timeout / 5xx** → 503 or 502 with message "AI service unavailable".
  - **IllegalArgumentException** (e.g. invalid RRULE) → 400.
  - **Exception** → 500 + generic message; log stack trace.
- Use small DTO for error body: timestamp, path, status, error, message, details (optional).

---

## 9. Configuration

- **RedisConfig:** RedisConnectionFactory from application.yml; optional RedisTemplate bean for cache/scheduling keys.
- **OllamaConfig:** @ConfigurationProperties(prefix = "ollama") for base-url, model, timeout; expose bean for OllamaClient to use.
- SchedulerConfig already covered above.

---

## 10. Docker

### 10.1 Dockerfile

- Multi-stage: build with Maven (maven:3.9-eclipse-temurin-17), copy jar; run with eclipse-temurin:17-jre. Expose 8080. Entrypoint: `java -jar /app.jar`. Use env for DB and Redis URLs.

### 10.2 docker-compose.yml

- **Services:**
  - **app:** build from Dockerfile; ports 8080:8080; env from `.env` or environment section (POSTGRES_*, REDIS_*, OLLAMA_BASE_URL); depends_on: postgres, redis, ollama.
  - **postgres:** image postgres:15-alpine; env POSTGRES_USER, POSTGRES_PASSWORD, POSTGRES_DB; volumes for data; ports 5432:5432.
  - **redis:** image redis:7-alpine; ports 6379:6379; optional volume.
  - **ollama:** image ollama/ollama; ports 11434:11434; optional volume for models.
- **Init:** document in README that after first start user must run `docker exec -it <ollama_container> ollama pull mistral`.

### 10.3 .env.example

- SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD, OLLAMA_BASE_URL (optional, default in app.yml).

---

## 11. Example REST Endpoints (Summary)

| Method | Path                   | Body                   | Description                                      |
| ------ | ---------------------- | ---------------------- | ------------------------------------------------ |
| POST   | /api/tasks             | TaskRequest            | Create task                                      |
| PUT    | /api/tasks/{id}        | TaskRequest            | Update task                                      |
| DELETE | /api/tasks/{id}        | —                      | Delete task                                      |
| GET    | /api/tasks/{id}        | —                      | Get task by id                                   |
| GET    | /api/tasks             | status, type, from, to | List/filter tasks                                |
| POST   | /api/agent/chat        | AgentRequest           | NL → intent + create/update/query/plan/log_study |
| POST   | /api/analytics/study   | StudyLogRequest        | Log study hours                                  |
| GET    | /api/analytics/study   | from, to               | Weekly study stats                               |
| GET    | /api/analytics/summary | week (optional)        | Weekly productivity summary (AI)                 |

---

## 12. Implementation Order

**Backend**

1. pom.xml, application.yml, package structure.
2. Enums and entities (Task, StudyLog); repositories.
3. DTOs and validation; GlobalExceptionHandler.
4. Config: Redis, Ollama, Scheduler.
5. OllamaClient → PromptTemplates → IntentClassifier → StructuredTaskParser.
6. TaskService, ReminderService, AnalyticsService (including study log), AgentService.
7. ReminderScheduler, WeeklySummaryScheduler.
8. TaskController, AgentController, AnalyticsController.
9. Dockerfile and docker-compose.yml; .env.example and README (run `ollama pull mistral`). Enable CORS for frontend origin.

**Frontend** (can run in parallel after API contract is clear)

1. Vite + React (JS), react-router-dom, API base URL.
2. API client layer; Layout + routing; placeholder pages.
3. Dashboard → Tasks (list + form + detail) → Agent Chat → Study Log → Analytics → Settings.
4. Polish: loading/error/empty states; CORS on backend.

---

## 13. Risks & Notes

- **Ollama response format:** Mistral may sometimes return text outside strict JSON; add retry or regex fallback to extract JSON block from response in StructuredTaskParser.
- **Recurrence:** For "every 5th" use RRULE `FREQ=MONTHLY;BYMONTHDAY=5`; next due date can be computed in ReminderService or on read to avoid storing infinite series.
- **Multi-tenancy:** Specification does not mandate auth; entities include optional userId so that JWT or session can be added later and all queries filtered by userId.
- **Async:** "Async where needed" can be applied to ReminderService.send (e.g. @Async) and WeeklySummaryScheduler (async per user) in a follow-up iteration.

---

## 14. Frontend (React + Vite + JavaScript)

Full UI covering: tasks, agent chat, study log, analytics/summary, and settings. Stack: **React 18**, **Vite**, **JavaScript** (no TypeScript).

### 14.1 Project setup

- **Create app:** `npm create vite@latest frontend -- --template react` (choose JavaScript).
- **Dependencies:** `react-router-dom` (routing), optional `axios` or use `fetch` for API calls.
- **Env:** `.env` with `VITE_API_BASE_URL=http://localhost:8080` (or backend URL). Access in code via `import.meta.env.VITE_API_BASE_URL`.

### 14.2 Folder structure

```
frontend/
  src/
    api/           # API client functions (tasks, agent, analytics)
    components/    # Reusable UI (TaskCard, Button, Input, Layout, Sidebar)
    pages/         # Route-level views
    context/       # Optional: AppContext for user/preferences
    hooks/         # Optional: useTasks, useAgentChat
    utils/         # date formatting, constants
    App.jsx
    main.jsx
  index.html
  vite.config.js
  package.json
```

### 14.3 API layer

- **api/client.js:** Base `fetch` wrapper: build URL from `VITE_API_BASE_URL`, set `Content-Type: application/json`, handle 4xx/5xx (throw or return error payload).
- **api/tasks.js:** `getTasks(params)`, `getTask(id)`, `createTask(body)`, `updateTask(id, body)`, `deleteTask(id)`.
- **api/agent.js:** `sendMessage(message)` → POST `/api/agent/chat`, returns `AgentResponse`.
- **api/analytics.js:** `logStudy(body)`, `getStudyLogs(from, to)`, `getWeeklySummary(week)`.

All return promises; pages/hooks call these and set local state.

### 14.4 Routing and pages

| Route        | Page       | Purpose                                                                                               |
| ------------ | ---------- | ----------------------------------------------------------------------------------------------------- |
| `/`          | Dashboard  | Overview: upcoming tasks (next 7 days), quick stats, link to chat                                     |
| `/tasks`     | TaskList   | List/filter tasks (status, type, date range); add/edit/delete                                        |
| `/tasks/:id` | TaskDetail | View and edit single task; show reminder status                                                       |
| `/chat`      | AgentChat  | Chat UI: input + message history; send to `/api/agent/chat`, display intent + summary or created task |
| `/study`     | StudyLog   | Form to log study (date, hours, optional subject); table or list of recent logs; weekly hours preview |
| `/analytics` | Analytics  | Weekly productivity summary (from API); optional chart for study hours per day                        |
| `/settings`  | Settings   | Placeholder: theme, API URL override, notification prefs (stub)                                       |

Use `React Router` `createBrowserRouter` and `RouterProvider` in `App.jsx`; layout with shared sidebar/nav so all pages have consistent navigation.

### 14.5 Key components

- **Layout:** Sidebar (links to Dashboard, Tasks, Chat, Study, Analytics, Settings) + main content area; responsive (sidebar collapses on small screens).
- **TaskCard:** Shows title, type, due date, status, priority; actions: edit, delete, mark complete. Used in Dashboard and TaskList.
- **TaskForm:** Controlled form for create/edit (title, type dropdown, due date, recurring checkbox, recurrence rule, priority). Submit calls API and then redirect or refresh list.
- **AgentChat:** Message list (user bubbles + assistant bubbles); input at bottom; on submit call `sendMessage`, append user message, then append assistant response (intent, summary, or "Task created: …").
- **StudyLogForm:** Date picker, hours number input, optional subject; submit calls `logStudy`.
- **WeeklySummary:** Fetches and displays AI summary text; optional loading and error states.

### 14.6 State and data flow

- **No global store required for MVP:** Each page uses `useState` + `useEffect` to fetch and hold data; form submits call API and then refetch or navigate.
- **Optional:** `createContext` for theme (light/dark) or API base URL so Settings can override; pass down via provider.
- **Agent chat history:** Keep last N messages in component state so the conversation is visible without backend persistence (or add backend chat history later).

### 14.7 Styling

- Use **CSS Modules** (`*.module.css`) per component or a single `index.css` with BEM-like class names to avoid clashes.
- Optional: add **Tailwind CSS** for faster layout and responsiveness; keep forms and cards readable and accessible (focus states, labels).

### 14.8 Backend integration

- **CORS:** Backend must allow frontend origin (e.g. `http://localhost:5173` in dev). Spring: `@CrossOrigin` on controllers or global WebMvcConfigurer.
- **Dev:** Run backend (e.g. `mvn spring-boot:run`) and frontend (`npm run dev`) separately; frontend proxies to backend via `VITE_API_BASE_URL`.
- **Docker (optional):** Add `frontend` service to docker-compose: build from Dockerfile (Node build → serve static with nginx); env `VITE_API_BASE_URL=http://app:8080` or public URL; or keep frontend dev server for local development and only deploy backend + static build later.

### 14.9 Implementation order (frontend)

1. Vite + React (JS) project; install react-router-dom; add `.env` and API base URL.
2. API client (client.js, tasks.js, agent.js, analytics.js).
3. Layout + routing; placeholder content per page.
4. Dashboard: fetch tasks (next 7 days), render TaskCards.
5. TaskList + TaskForm: CRUD tasks; TaskDetail page.
6. AgentChat: input, send message, display response.
7. StudyLog: form + list of logs; optional weekly bar chart.
8. Analytics: fetch and show weekly summary.
9. Settings: stub page; optional theme toggle.
10. Polish: loading states, error messages, empty states; CORS on backend.

---

## 15. Hosting & Deployment

The plan does **not** currently specify a cloud provider or host—only that the app runs via **Docker** and **docker-compose**. Below is where and how you can host both frontend and backend.

### 15.1 What the plan assumes today

- **Backend:** One Docker image (Spring Boot app); Postgres, Redis, and Ollama as separate containers in the same compose file.
- **Frontend:** Either served by a separate container (e.g. nginx serving a Vite build) or run as a dev server during development. `VITE_API_BASE_URL` points at the backend.

So: **how** = Docker/docker-compose; **where** = not specified (could be your laptop, a VPS, or a cloud).

### 15.2 Where to host (options)

| Option | Where | Frontend | Backend + DB + Redis + Ollama | Best for |
|--------|--------|----------|--------------------------------|----------|
| **Local / dev** | Your machine | `npm run dev` (port 5173) | `docker-compose up` (app, postgres, redis, ollama) | Day-to-day development |
| **Single server (VPS)** | One Linux VM (e.g. DigitalOcean, Linode, Hetzner, AWS EC2) | Same machine: nginx serves static build; or reverse proxy to Node in dev | Same machine: docker-compose runs app, postgres, redis, ollama | Personal / small-team production, full control |
| **Cloud PaaS (split)** | e.g. Railway, Render, Fly.io | Frontend: static site or container on same PaaS | Backend + Postgres + Redis on PaaS; **Ollama on a separate GPU VM** (or same VM if enough RAM) | If you want managed DB and easy deploys but still self-host Ollama |
| **Fully managed (no Ollama on your side)** | N/A | Any static host (Vercel, Netlify, S3+CloudFront) | Backend + DB on AWS/GCP/Azure; **replace Ollama with a hosted LLM API** (e.g. Mistral API, OpenAI) | Production without self-hosted AI |

**Important:** Ollama + Mistral 7B runs on **CPU or GPU** and needs enough **RAM** (~4–8 GB for 7B). Many cheap VPS/containers are CPU-only and may be slow; GPU options (e.g. cloud GPU instances) cost more. So "where to host" is tied to whether you keep Ollama self-hosted or switch to a hosted LLM later.

### 15.3 Recommended approach for "self-hosted Ollama"

- **Development:** Local. Frontend: `npm run dev`. Backend + Postgres + Redis + Ollama: `docker-compose up` (all on localhost).
- **Production (personal / single user):**
  - **One VPS** (e.g. 8 GB RAM, 4 vCPU): same server runs everything.
  - **docker-compose** runs: Spring Boot **app**, **postgres**, **redis**, **ollama**.
  - **Frontend:** Build with `npm run build`; add a **frontend** service in docker-compose that builds the React app and serves it with **nginx** (or Caddy), or copy the build into an nginx container. Reverse proxy (nginx or Caddy) on the host: public port 80/443 → frontend (static) and `/api` → backend (port 8080).
  - **Domain / HTTPS:** Use Let's Encrypt (e.g. certbot) or Caddy's automatic HTTPS.

So in this setup: **frontend and backend are both hosted on the same VPS**; frontend = static files served by nginx (or Caddy); backend = Spring Boot in Docker; Ollama stays on that server.

### 15.4 Summary

| Component | Where it's hosted (recommended for self-hosted Ollama) |
|-----------|--------------------------------------------------------|
| **Frontend** | Same VPS as backend: nginx (or Caddy) serves the Vite build; reverse proxy in front. |
| **Backend** | Same VPS: Docker container from docker-compose (Spring Boot app). |
| **Postgres** | Same VPS: Docker container from docker-compose. |
| **Redis** | Same VPS: Docker container from docker-compose. |
| **Ollama (Mistral)** | Same VPS: Docker container from docker-compose; `ollama pull mistral` after first deploy. |

The plan stays **host-agnostic** (no specific cloud or vendor); this section documents **how** (Docker + optional nginx for frontend) and **where** you can run it (local vs single VPS vs split cloud), with a clear recommendation for a single-VPS deployment when keeping Ollama self-hosted.
