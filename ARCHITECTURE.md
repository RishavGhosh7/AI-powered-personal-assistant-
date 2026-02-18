# Architecture Overview

AI-Powered Personal Productivity Agent — high-level architecture.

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
