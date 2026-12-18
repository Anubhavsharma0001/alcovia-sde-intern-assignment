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

## Architecture

The application follows a layered architecture to keep API handling, business logic, and access-control responsibilities separate.

### Request Flow

```text
Client / AI Assistant
        |
        v
   REST Controller
        |
        v
    Tool Service
        |
        v
 Access Control
        |
        v
   Data Service
        |
        v
   JSON Data Files
        |
        v
  JSON Response
```

### Main Responsibilities

- **Controller:** Receives HTTP requests and returns structured responses.
- **Service:** Executes the requested tool's business logic.
- **Access Control:** Verifies whether the caller can access the requested student's information.
- **Data Handling:** Reads and updates the provided JSON datasets.
- **Action Logging:** Records successful operations for auditing and tracking.

## Project Structure

```text
src/main/java/
└── com/alcovia/
    ├── controller/
    ├── service/
    ├── security/
    ├── model/
    └── exception/

src/main/resources/
└── data/
    ├── students.json
    ├── parents.json
    ├── coaches.json
    ├── roadmaps.json
    ├── sessions.json
    ├── progress_logs.json
    ├── faqs.json
    └── meta.json
```

*Note: Update this structure to match the actual package and folder names in your repository.*

## Access Control

The application supports three caller roles:

| Role | Access |
|---|---|
| Teen | Own student information |
| Parent | Information of linked children |
| Coach | Information of assigned students |

Access is checked before student-specific information is returned or an action is performed.

Unauthorized requests are rejected instead of exposing restricted information.

## Error Handling

The API uses a consistent response structure for successful and unsuccessful requests.

### Success Response

```json
{
  "ok": true,
  "data": {}
}
```

### Error Response

```json
{
  "ok": false,
  "error": {
    "code": "forbidden",
    "message": "Access denied."
  }
}
```

Supported error categories:

- `forbidden`
- `not_found`
- `invalid_request`
- `needs_clarification`

## Design Decisions

### 1. Why Java and Spring Boot?

Java and Spring Boot provide a structured way to build REST APIs, organize business logic, handle requests, and maintain a modular backend.

### 2. Why JSON-based storage?

The assignment provides JSON datasets. Using these files avoids introducing unnecessary database infrastructure and keeps the implementation aligned with the provided data.

### 3. Why centralized access control?

A shared authorization component helps maintain consistent permission checks across all tools and reduces duplicated security logic.

### 4. Why action logging?

Action logs provide a record of operations such as session rescheduling, coach escalation, and feedback submission.

### 5. Why use meta.json?

The supplied metadata provides a fixed reference date and time, making time-dependent operations predictable and consistent during testing.

## Assumptions and Limitations

- The application uses the supplied datasets as its initial data source.
- The implementation is designed for the assignment's local execution environment.
- Notifications are not sent to students, parents, or coaches.
- The reset operation restores the initial dataset and clears recorded actions.
- JSON-based storage is suitable for this assignment but is not intended to replace a transactional database in a production multi-user environment.

## Future Improvements

- Replace JSON storage with PostgreSQL.
- Introduce authentication using Spring Security and JWT.
- Add integration tests for all tool endpoints.
- Add structured logging and monitoring.
- Introduce transactional data updates.
- Add notification integration for session changes.

## Author

**Anubhav Sharma**

SDE Intern Take-Home Assignment

GitHub: https://github.com/Anubhavsharma0001
