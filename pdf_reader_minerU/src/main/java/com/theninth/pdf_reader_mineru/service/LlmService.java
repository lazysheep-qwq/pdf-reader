package com.theninth.pdf_reader_mineru.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
public class LlmService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${thirdparty.qwen.base-url:https://dashscope.aliyuncs.com/compatible-mode/v1}")
    private String baseUrl;

    @Value("${thirdparty.qwen.api-key:}")
    private String apiKey;

    public String generateReport(String prompt) {
        // Example: call chat completion compatible endpoint. Adjust per your SDK.
        String url = baseUrl + "/chat/completions";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (apiKey != null && !apiKey.isBlank()) headers.setBearerAuth(apiKey);

        Map<String, Object> payload = Map.of(
                "model", "qwen-plus", // adjust
                "messages", new Object[] { Map.of("role","user", "content", prompt) }
        );

        HttpEntity<Map<String, Object>> req = new HttpEntity<>(payload, headers);
        ResponseEntity<Map> resp = restTemplate.postForEntity(url, req, Map.class);
        if (resp == null || !resp.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("LLM request failed: " + (resp == null ? "null" : resp.getStatusCode()));
        }
        Map body = resp.getBody();
        // parse body to get textual response — depends on API shape. Adjust if needed.
        // Here assume body.get("choices")[0].message.content
        try {
            Object[] choices = ((List)body.get("choices")).toArray();
            if (choices.length > 0) {
                Map c0 = (Map) choices[0];
                Map message = (Map) c0.get("message");
                String content = (String) message.get("content");
                return content;
            } else {
                throw new RuntimeException("empty LLM choices");
            }
        } catch (Exception ex) {
            throw new RuntimeException("Failed to parse LLM response: " + ex.getMessage() + " raw:" + body);
        }
    }
}
