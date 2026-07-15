package com.sauravcrm.controller;

import com.sauravcrm.service.LlmService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {

    private final LlmService llmService;

    public HealthController(LlmService llmService) {
        this.llmService = llmService;
    }

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "ok");
        result.put("llmProvider", llmService.getProviderStatus());
        return result;
    }
}
