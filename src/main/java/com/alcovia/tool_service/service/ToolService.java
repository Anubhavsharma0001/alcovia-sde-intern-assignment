
package com.alcovia.tool_service.service;

import com.alcovia.tool_service.config.DataLoader;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ToolService {

    private final DataLoader data;
    private final PermissionService permissions;
    private final JsonMapper mapper = JsonMapper.builder().build();

    public ToolService(DataLoader data, PermissionService permissions) {
        this.data = data;
        this.permissions = permissions;
    }

    public Map<String, Object> execute(
            String tool, String callerId, String role,
            Map<String, Object> args) {

        if (callerId == null || role == null || args == null ||
                !List.of("teen", "parent", "coach").contains(role)) {
            return error("invalid_request", "Invalid caller details or arguments.");
        }

        if (!validCaller(callerId, role)) {
            return error("forbidden", "Caller is not authorized.");
        }

        try {
            Object result = switch (tool) {
                case "list_students" -> listStudents(callerId, role, args);
                case "get_roadmap" -> getRoadmap(callerId, role, args);
                case "list_sessions" -> listSessions(callerId, role, args);
                case "get_progress" -> getProgress(callerId, role, args);
                case "search_faqs" -> searchFaqs(args);
                case "reschedule_session" -> reschedule(callerId, role, args);
                case "escalate_to_coach" -> escalate(callerId, role, args);
                case "log_feedback" -> feedback(callerId, role, args);
                default -> throw new IllegalArgumentException("Unknown tool.");
            };

            return Map.of("ok", true, "data", result);

        } catch (SecurityException e) {
            return error("forbidden", e.getMessage());
        } catch (NoSuchElementException e) {
            return error("not_found", e.getMessage());
        } catch (IllegalArgumentException e) {
            return error("invalid_request", e.getMessage());
        } catch (Exception e) {
            return error("invalid_request", "Unable to process request.");
        }
    }

    private boolean validCaller(String id, String role) {
        String file = switch (role) {
            case "teen" -> "students.json";
            case "parent" -> "parents.json";
            case "coach" -> "coaches.json";
            default -> "";
        };

        JsonNode list = data.getData(file);
        if (list == null || !list.isArray()) return false;

        String field = switch (role) {
            case "teen" -> "student_id";
            case "parent" -> "parent_id";
            default -> "coach_id";
        };

        for (JsonNode item : list) {
            if (id.equals(item.path(field).asText())) return true;
        }
        return false;
    }

    private String required(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null || value.toString().isBlank())
            throw new IllegalArgumentException(key + " is required.");
        return value.toString();
    }

    private void checkAccess(String caller, String role, String student) {
        if (!permissions.studentExists(student))
            throw new NoSuchElementException("Student not found.");
        if (!permissions.canAccessStudent(caller, role, student))
            throw new SecurityException("You cannot access this student.");
    }

    private Map<String, Object> listStudents(
            String caller, String role, Map<String, Object> args) {

        String filter = args.getOrDefault("name", "").toString().toLowerCase();
        List<Map<String, Object>> result = new ArrayList<>();

        for (JsonNode s : permissions.getAccessibleStudents(caller, role)) {
            if (s.path("name").asText().toLowerCase().contains(filter)) {
                result.add(Map.of(
                        "student_id", s.path("student_id").asText(),
                        "name", s.path("name").asText(),
                        "grade", s.path("grade").asText(),
                        "coach_id", s.path("coach_id").asText(),
                        "status", s.path("status").asText()
                ));
            }
        }
        return Map.of("students", result);
    }

    private Map<String, Object> getRoadmap(
            String caller, String role, Map<String, Object> args) {

        String id = required(args, "student_id");
        checkAccess(caller, role, id);

        for (JsonNode r : data.getData("roadmaps.json")) {
            if (id.equals(r.path("student_id").asText())) {
                return Map.of(
                        "student_id", id,
                        "updated_at", r.path("updated_at").asText(),
                        "goals", r.path("goals")
                );
            }
        }
        throw new NoSuchElementException("Roadmap not found.");
    }

    private Map<String, Object> listSessions(
            String caller, String role, Map<String, Object> args) {

        String id = required(args, "student_id");
        checkAccess(caller, role, id);

        String status = args.getOrDefault("status", "").toString();
        OffsetDateTime now = OffsetDateTime.parse(
                data.getData("meta.json").path("now").asText());

        List<JsonNode> matching = new ArrayList<>();

        for (JsonNode s : data.getData("sessions.json")) {
            if (!id.equals(s.path("student_id").asText())) continue;

            OffsetDateTime start = OffsetDateTime.parse(s.path("start").asText());
            String actualStatus = s.path("status").asText();

            if ("upcoming".equals(status) &&
                    (!start.isAfter(now) || !"scheduled".equals(actualStatus))) continue;

            if ("past".equals(status) &&
                    start.isAfter(now)) continue;

            matching.add(s);
        }

        matching.sort(Comparator.comparing(
                s -> OffsetDateTime.parse(s.path("start").asText())));

        List<Map<String, Object>> result = new ArrayList<>();
        for (JsonNode s : matching) result.add(publicSession(s));

        return Map.of("sessions", result);
    }

    private Map<String, Object> publicSession(JsonNode s) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("session_id", s.path("session_id").asText());
        result.put("student_id", s.path("student_id").asText());
        result.put("type", s.path("type").asText());
        result.put("mentor_name", s.path("mentor_name").asText());
        result.put("start", s.path("start").asText());
        result.put("duration_min", s.path("duration_min").asInt());
        result.put("status", s.path("status").asText());
        result.put("summary", s.path("summary_for_family").asText(""));
        return result;
    }

    private Map<String, Object> getProgress(
            String caller, String role, Map<String, Object> args) {

        String id = required(args, "student_id");
        checkAccess(caller, role, id);

        String from = args.getOrDefault("from", "").toString();
        String to = args.getOrDefault("to", "").toString();

        List<JsonNode> matching = new ArrayList<>();

        for (JsonNode log : data.getData("progress_logs.json")) {
            if (!id.equalsIgnoreCase(log.path("student_id").asText())) continue;

            String date = normalDate(log.path("date").asText());
            if (!from.isBlank() && date.compareTo(from) < 0) continue;
            if (!to.isBlank() && date.compareTo(to) > 0) continue;

            matching.add(log);
        }

        matching.sort(Comparator.comparing(
                l -> normalDate(l.path("date").asText())));

        List<Map<String, Object>> result = new ArrayList<>();
        for (JsonNode l : matching) {
            result.add(Map.of(
                    "log_id", l.path("log_id").asText(),
                    "student_id", l.path("student_id").asText(),
                    "date", normalDate(l.path("date").asText()),
                    "text", l.path("text").asText()
            ));
        }
        return Map.of("entries", result);
    }

    private String normalDate(String date) {
        if (date.contains("/")) {
            return LocalDate.parse(date,
                    DateTimeFormatter.ofPattern("dd/MM/yyyy")).toString();
        }
        return date;
    }

    private Map<String, Object> searchFaqs(Map<String, Object> args) {
        String query = required(args, "query").toLowerCase();
        List<Map<String, Object>> results = new ArrayList<>();

        for (JsonNode faq : data.getData("faqs.json")) {
            String question = faq.path("question").asText();
            String answer = faq.path("answer").asText();

            if ((question + " " + answer).toLowerCase().contains(query)) {
                results.add(Map.of(
                        "faq_id", faq.path("faq_id").asText(),
                        "question", question,
                        "answer", answer,
                        "updated_at", faq.path("updated_at").asText()
                ));
            }
        }
        return Map.of("results", results);
    }

    private Map<String, Object> reschedule(
            String caller, String role, Map<String, Object> args) {

        String sessionId = required(args, "session_id");
        String newDate = required(args, "new_datetime");

        OffsetDateTime newTime;
        try {
            newTime = OffsetDateTime.parse(newDate);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "new_datetime must include date, time and timezone.");
        }

        OffsetDateTime now = OffsetDateTime.parse(
                data.getData("meta.json").path("now").asText());

        if (!newTime.isAfter(now))
            throw new IllegalArgumentException("New time must be in the future.");

        ArrayNode sessions = (ArrayNode) data.getData("sessions.json");

        for (int i = 0; i < sessions.size(); i++) {
            JsonNode s = sessions.get(i);

            if (!sessionId.equals(s.path("session_id").asText())) continue;

            checkAccess(caller, role, s.path("student_id").asText());

            if (!"scheduled".equals(s.path("status").asText()))
                throw new IllegalArgumentException("Only scheduled sessions can be rescheduled.");

            OffsetDateTime oldTime = OffsetDateTime.parse(s.path("start").asText());
            if (!oldTime.isAfter(now.plusHours(24)))
                throw new IllegalArgumentException("At least 24 hours' notice is required.");

            ObjectNode updated = ((ObjectNode) s).deepCopy();
            updated.put("start", newDate);
            sessions.set(i, updated);
            data.updateData("sessions.json", sessions);

            logAction("reschedule_session", sessionId);

            return Map.of("session", publicSession(updated));
        }
        throw new NoSuchElementException("Session not found.");
    }

    private Map<String, Object> escalate(
            String caller, String role, Map<String, Object> args) {

        String id = required(args, "student_id");
        String reason = required(args, "reason");
        String summary = required(args, "summary");
        checkAccess(caller, role, id);

        String coachId = "";
        for (JsonNode s : data.getData("students.json")) {
            if (id.equals(s.path("student_id").asText())) {
                coachId = s.path("coach_id").asText();
                break;
            }
        }

        String taskId = UUID.randomUUID().toString();
        logAction("escalate_to_coach", taskId);

        return Map.of("task", Map.of(
                "task_id", taskId,
                "student_id", id,
                "coach_id", coachId,
                "reason", reason
        ));
    }

    private Map<String, Object> feedback(
            String caller, String role, Map<String, Object> args) {

        String id = required(args, "student_id");
        String text = required(args, "text");
        checkAccess(caller, role, id);

        String feedbackId = UUID.randomUUID().toString();
        logAction("log_feedback", feedbackId);

        return Map.of("feedback", Map.of(
                "feedback_id", feedbackId,
                "student_id", id
        ));
    }

    private void logAction(String action, String id) {
        try {
            String line = mapper.writeValueAsString(Map.of(
                    "action", action,
                    "id", id,
                    "timestamp", data.getData("meta.json").path("now").asText()
            ));
            Files.writeString(Path.of("actions_log.jsonl"),
                    line + System.lineSeparator(),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not save action.");
        }
    }

    private Map<String, Object> error(String code, String message) {
        return Map.of("ok", false,
                "error", Map.of("code", code, "message", message));
    }
}
