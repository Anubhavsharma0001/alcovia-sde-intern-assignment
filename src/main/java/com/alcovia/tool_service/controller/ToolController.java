
package com.alcovia.tool_service.controller;

import com.alcovia.tool_service.service.ToolService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/tools")
public class ToolController {

    private final ToolService toolService;

    public ToolController(ToolService toolService) {
        this.toolService = toolService;
    }

    @GetMapping
    public Map<String, Object> getTools() {

        List<Map<String, Object>> tools = new ArrayList<>();

        tools.add(tool("list_students",
                "List students accessible to the caller.",
                Map.of("name", "string"),
                List.of()));

        tools.add(tool("get_roadmap",
                "Get a student's learning roadmap.",
                Map.of("student_id", "string"),
                List.of("student_id")));

        tools.add(tool("list_sessions",
                "List a student's sessions.",
                Map.of(
                        "student_id", "string",
                        "status", "string"
                ),
                List.of("student_id")));

        tools.add(tool("get_progress",
                "Get a student's progress logs.",
                Map.of(
                        "student_id", "string",
                        "from", "string",
                        "to", "string"
                ),
                List.of("student_id")));

        tools.add(tool("search_faqs",
                "Search frequently asked questions.",
                Map.of("query", "string"),
                List.of("query")));

        tools.add(tool("reschedule_session",
                "Reschedule an eligible session.",
                Map.of(
                        "session_id", "string",
                        "new_datetime", "string"
                ),
                List.of("session_id", "new_datetime")));

        tools.add(tool("escalate_to_coach",
                "Create a coach escalation task.",
                Map.of(
                        "student_id", "string",
                        "reason", "string",
                        "summary", "string"
                ),
                List.of("student_id", "reason", "summary")));

        tools.add(tool("log_feedback",
                "Save feedback for a student.",
                Map.of(
                        "student_id", "string",
                        "text", "string"
                ),
                List.of("student_id", "text")));

        return Map.of("tools", tools);
    }

    private Map<String, Object> tool(
            String name,
            String description,
            Map<String, String> parameters,
            List<String> required) {

        Map<String, Object> properties = new LinkedHashMap<>();

        parameters.forEach((key, type) ->
                properties.put(key, Map.of("type", type)));

        return Map.of(
                "name", name,
                "description", description,
                "input_schema", Map.of(
                        "type", "object",
                        "properties", properties,
                        "required", required
                )
        );
    }

    @PostMapping("/{toolName}")
    public Map<String, Object> executeTool(
            @PathVariable String toolName,
            @RequestBody Map<String, Object> request) {

        String callerId = request.get("caller_id") == null
                ? null : request.get("caller_id").toString();

        String role = request.get("role") == null
                ? null : request.get("role").toString();

        Object rawArgs = request.get("args");

        if (!(rawArgs instanceof Map<?, ?>)) {
            return Map.of(
                    "ok", false,
                    "error", Map.of(
                            "code", "invalid_request",
                            "message", "args must be a JSON object."
                    )
            );
        }

        Map<String, Object> args = new HashMap<>();

        ((Map<?, ?>) rawArgs).forEach((key, value) ->
                args.put(String.valueOf(key), value));

        return toolService.execute(toolName, callerId, role, args);
    }
}
