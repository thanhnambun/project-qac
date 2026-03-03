package com.ra.base_spring_boot.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ra.base_spring_boot.dto.resp.AiModerationResponse;
import com.ra.base_spring_boot.service.AiModerationClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class GeminiModerationClient implements AiModerationClient {

    @Value("${gemini.api-key}")
    private String apiKey;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent";

    @Override
    public AiModerationResponse checkContent(String content) {
        try {
            String url = GEMINI_URL;

            String prompt = "Phân tích nội dung sau đây để tìm các yếu tố: độc hại, xúc phạm, thô tục, hoặc nhạy cảm. "
                    +
                    "Chỉ trả về định dạng JSON duy nhất như sau: {\"isToxic\": true/false, \"reason\": \"lý do ngắn gọn\"}. "
                    +
                    "Nội dung: " + content;

            Map<String, Object> requestBody = new HashMap<>();
            Map<String, Object> part = new HashMap<>();
            part.put("text", prompt);
            Map<String, Object> contentMap = new HashMap<>();
            contentMap.put("parts", Collections.singletonList(part));
            requestBody.put("contents", Collections.singletonList(contentMap));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-goog-api-key", apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            String responseStr = restTemplate.postForObject(url, entity, String.class);
            log.info("Gemini raw response: {}", responseStr);

            return parseGeminiResponse(responseStr);

        } catch (org.springframework.web.client.HttpClientErrorException e) {
            log.error("Lỗi từ Google (4xx): {}", e.getResponseBodyAsString());
            return AiModerationResponse.builder().isToxic(false).reason("Google lỗi: " + e.getResponseBodyAsString())
                    .build();
        } catch (Exception e) {
            log.error("Lỗi hệ thống: {}", e.getMessage());
            return AiModerationResponse.builder().isToxic(false).reason("Lỗi: " + e.getMessage()).build();
        }

    }

    private AiModerationResponse parseGeminiResponse(String responseStr) {
        try {
            JsonNode root = objectMapper.readTree(responseStr);
            String textResponse = root.path("candidates").get(0).path("content").path("parts").get(0).path("text")
                    .asText();

            // Clean markdown if AI returns it
            String cleanJson = textResponse.replaceAll("```json", "").replaceAll("```", "").trim();
            JsonNode resultNode = objectMapper.readTree(cleanJson);

            return AiModerationResponse.builder()
                    .isToxic(resultNode.path("isToxic").asBoolean())
                    .reason(resultNode.path("reason").asText())
                    .build();
        } catch (Exception e) {
            log.warn("Failed to parse Gemini JSON response: {}", e.getMessage());
            return AiModerationResponse.builder().isToxic(false).reason("Parse error").build();
        }
    }
}
