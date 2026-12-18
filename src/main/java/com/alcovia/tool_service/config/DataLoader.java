
package com.alcovia.tool_service.config;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DataLoader {

    private final JsonMapper mapper = JsonMapper.builder().build();

    private final Map<String, JsonNode> data = new ConcurrentHashMap<>();
    private final Map<String, JsonNode> originalData = new ConcurrentHashMap<>();

    private final String[] files = {
            "students.json",
            "parents.json",
            "coaches.json",
            "roadmaps.json",
            "sessions.json",
            "progress_logs.json",
            "faqs.json",
            "meta.json"
    };

    @PostConstruct
    public void loadData() {
        try {
            for (String file : files) {

                ClassPathResource resource =
                        new ClassPathResource("data/" + file);

                try (InputStream input = resource.getInputStream()) {
                    JsonNode json = mapper.readTree(input);

                    data.put(file, json);
                    originalData.put(file, json.deepCopy());
                }
            }

            System.out.println("All JSON data loaded successfully!");

        } catch (Exception e) {
            throw new RuntimeException("Failed to load JSON data", e);
        }
    }

    public JsonNode getData(String fileName) {
        return data.get(fileName);
    }

    public void resetData() {
        originalData.forEach((file, json) ->
                data.put(file, json.deepCopy())
        );
    }

    public void updateData(String fileName, JsonNode json) {
        data.put(fileName, json);
    }
}
