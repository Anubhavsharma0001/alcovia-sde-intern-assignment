# Alcovia SDE Intern Assignment – Tool Service

## Overview
A REST-based backend service that exposes eight tools for managing student learning information, sessions, progress, FAQs, feedback, and coach escalations.

Built using Java 21 and Spring Boot.

## Technologies
- Java 21
- Spring Boot
- Maven
- REST APIs
- JSON-based data storage

## Setup and Run

### Prerequisites
- Java 21
- Maven (or use the included Maven Wrapper)

### Run the application

**Windows:**
```powershell
.\mvnw.cmd spring-boot:run
```

The application runs at:
`http://localhost:8080`

## Available Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/tools` | List all available tools |
| POST | `/tools/list_students` | List accessible students |
| POST | `/tools/get_roadmap` | Get student roadmap |
| POST | `/tools/list_sessions` | List student sessions |
| POST | `/tools/get_progress` | Get progress logs |
| POST | `/tools/search_faqs` | Search FAQs |
| POST | `/tools/reschedule_session` | Reschedule a session |
| POST | `/tools/escalate_to_coach` | Escalate to coach |
| POST | `/tools/log_feedback` | Log feedback |
| POST | `/reset` | Restore original data and clear action log |

## Request Format

Example:

```json
{
  "caller_id": "ST001",
  "role": "teen",
  "args": {
    "student_id": "ST001"
  }
}
```

Supported roles: `teen`, `parent`, `coach`.

## Testing

Run automated tests:

```powershell
.\mvnw.cmd clean test
```

The endpoints were also manually tested using Postman.

## Data and Privacy

- Uses the provided JSON datasets.
- Checks caller permissions before returning student-specific information.
- Exposes family-safe session summaries rather than internal notes.
- Uses the fixed time supplied in `meta.json`.
- Records successful actions in `actions_log.jsonl`.
- Does not send notifications.

## Reset

Send a POST request to:

`http://localhost:8080/reset`

This restores the original data and clears the action log.
