
package com.alcovia.tool_service.service;

import com.alcovia.tool_service.config.DataLoader;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

@Service
public class PermissionService {

    private final DataLoader dataLoader;

    public PermissionService(DataLoader dataLoader) {
        this.dataLoader = dataLoader;
    }

    // Check whether caller can access a particular student
    public boolean canAccessStudent(
            String callerId,
            String role,
            String studentId) {

        if (callerId == null || role == null || studentId == null) {
            return false;
        }

        JsonNode students = dataLoader.getData("students.json");

        if (students == null || !students.isArray()) {
            return false;
        }

        for (JsonNode student : students) {

            if (!studentId.equals(student.path("student_id").asText())) {
                continue;
            }

            if ("teen".equals(role)) {
                return callerId.equals(student.path("student_id").asText());
            }

            if ("parent".equals(role)) {
                JsonNode parentIds = student.path("parent_ids");

                for (JsonNode parentId : parentIds) {
                    if (callerId.equals(parentId.asText())) {
                        return true;
                    }
                }
                return false;
            }

            if ("coach".equals(role)) {
                return callerId.equals(student.path("coach_id").asText());
            }

            return false;
        }

        return false;
    }

    // Get only students the caller is allowed to access
    public List<JsonNode> getAccessibleStudents(
            String callerId,
            String role) {

        List<JsonNode> result = new ArrayList<>();

        JsonNode students = dataLoader.getData("students.json");

        if (students == null || !students.isArray()) {
            return result;
        }

        for (JsonNode student : students) {

            String studentId = student.path("student_id").asText();

            if (canAccessStudent(callerId, role, studentId)) {
                result.add(student);
            }
        }

        return result;
    }

    // Check if student exists
    public boolean studentExists(String studentId) {

        JsonNode students = dataLoader.getData("students.json");

        if (students == null || !students.isArray()) {
            return false;
        }

        for (JsonNode student : students) {
            if (studentId.equals(student.path("student_id").asText())) {
                return true;
            }
        }

        return false;
    }
}
