package com.sauravcrm.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * Thin LLM abstraction, same pattern as the bss-oss-agent project:
 *   sauravcrm.llm.provider = groq | ollama | (blank)
 * If no provider is configured, or the call fails for any reason, callers
 * should fall back to heuristic/rule-based responses so every AI feature
 * still works with zero setup.
 */
@Service
public class LlmService {

    @Value("${sauravcrm.llm.provider:}")
    private String provider;

    @Value("${sauravcrm.llm.groq.api-key:}")
    private String groqApiKey;

    @Value("${sauravcrm.llm.groq.model:llama-3.1-8b-instant}")
    private String groqModel;

    @Value("${sauravcrm.llm.ollama.base-url:http://localhost:11434}")
    private String ollamaBaseUrl;

    @Value("${sauravcrm.llm.ollama.model:llama3}")
    private String ollamaModel;

    private final RestTemplate restTemplate = new RestTemplate();

    /** Returns the LLM response, or null if not configured / the call failed. */
    @SuppressWarnings("unchecked")
    public String generate(String prompt, String system) {
        try {
            if ("groq".equalsIgnoreCase(provider)) {
                if (groqApiKey == null || groqApiKey.isBlank()) return null;
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.setBearerAuth(groqApiKey);

                Map<String, Object> body = Map.of(
                        "model", groqModel,
                        "max_tokens", 400,
                        "messages", List.of(
                                Map.of("role", "system", "content", system == null ? "You are a helpful telecom CRM assistant." : system),
                                Map.of("role", "user", "content", prompt)
                        )
                );
                HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
                Map<String, Object> response = restTemplate.postForObject(
                        "https://api.groq.com/openai/v1/chat/completions", entity, Map.class);
                if (response == null) return null;
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
                if (choices == null || choices.isEmpty()) return null;
                Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                return message == null ? null : String.valueOf(message.get("content")).trim();
            }

            if ("ollama".equalsIgnoreCase(provider)) {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                Map<String, Object> body = Map.of(
                        "model", ollamaModel,
                        "prompt", system == null ? prompt : (system + "\n\n" + prompt),
                        "stream", false
                );
                HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
                Map<String, Object> response = restTemplate.postForObject(
                        ollamaBaseUrl + "/api/generate", entity, Map.class);
                if (response == null || response.get("response") == null) return null;
                return String.valueOf(response.get("response")).trim();
            }
        } catch (Exception e) {
            System.out.println("[LlmService] provider call failed, falling back to heuristics: " + e.getMessage());
        }
        return null; // no provider configured, or call failed
    }

    public String getProviderStatus() {
        if (provider == null || provider.isBlank()) return "none (heuristic fallback active)";
        return provider;
    }
}
