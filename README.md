# Alcovia SDE Intern Assignment – Tool Service

## Overview
A REST-based backend service exposing eight tools for managing student learning information, roadmaps, sessions, progress, FAQs, feedback, and coach escalations.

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

The application runs at `http://localhost:8080`.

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

## Data Findings

The supplied dataset is divided into separate JSON files for students, parents, coaches, roadmaps, sessions, progress logs, FAQs, and application time metadata.

Key observations:
- A student can have multiple linked parents.
- A parent can be linked to multiple students.
- Each student has an assigned coach.
- Session records contain internal notes and family-facing summaries. Only family-facing summaries should be returned.
- `meta.json` provides a fixed application date and time that must be used instead of the system clock.
- The datasets contain relationships that require permission checks before accessing student information.

## Assumptions and Design Decisions

- Teens can access their own records only.
- Parents can access records of their linked students only.
- Coaches can access records of students assigned to them only.
- Internal session notes are never exposed in API responses.
- The fixed time in `meta.json` is used for date and time comparisons.
- Only eligible scheduled sessions can be rescheduled.
- Successful actions are appended to `actions_log.jsonl`.
- Action tools do not send notifications.
- The reset endpoint restores the original JSON datasets and clears the action log.
- Invalid requests, unauthorized access, and missing records return structured error responses.

## Testing

Run automated tests:

```powershell
.\mvnw.cmd clean test
```

The API endpoints were also manually tested using Postman.

Important test scenarios include:
- Role-based access control.
- Unauthorized student access.
- Valid and invalid requests.
- Student roadmap and session retrieval.
- Progress date filtering.
- FAQ searches.
- Session rescheduling and updated session retrieval.
- Action logging and reset behaviour.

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
