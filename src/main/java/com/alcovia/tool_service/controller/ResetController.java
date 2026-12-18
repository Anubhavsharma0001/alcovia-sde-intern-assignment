
package com.alcovia.tool_service.controller;

import com.alcovia.tool_service.config.DataLoader;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
public class ResetController {

    private final DataLoader dataLoader;

    public ResetController(DataLoader dataLoader) {
        this.dataLoader = dataLoader;
    }

    @PostMapping("/reset")
    public Map<String, Object> reset() {
        dataLoader.resetData();

        try {
            Files.writeString(
                    Path.of("actions_log.jsonl"),
                    "",
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
            );
        } catch (Exception e) {
            return Map.of("ok", false, "message", "Could not clear action log.");
        }

        return Map.of("ok", true, "message", "Data reset successfully.");
    }
}
