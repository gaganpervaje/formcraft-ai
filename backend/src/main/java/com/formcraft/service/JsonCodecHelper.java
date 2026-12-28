package com.formcraft.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Shared JSON serialization/deserialization helpers for theme configs, options, and multi-select answers.
 */
@Component
public class JsonCodecHelper {

    public static final String DEFAULT_THEME_JSON = """
            {
              "preset": "ocean-gradient",
              "backgroundType": "gradient",
              "backgroundColor": "#eff6ff",
              "backgroundGradient": "linear-gradient(135deg, #0f172a 0%, #1e3a8a 45%, #0ea5e9 100%)",
              "backgroundImageUrl": "",
              "cardColor": "#ffffff",
              "textColor": "#0f172a",
              "mutedTextColor": "#475569",
              "accentColor": "#2563eb",
              "fontFamily": "Inter",
              "cardStyle": "rounded-elevated",
              "bannerUrl": "",
              "bannerOverlayOpacity": 0.35
            }
            """;

    private final ObjectMapper objectMapper;

    public JsonCodecHelper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            List<String> parsed = objectMapper.readValue(json, new TypeReference<>() {
            });
            if (parsed == null) {
                return Collections.emptyList();
            }
            List<String> cleaned = new ArrayList<>();
            for (String item : parsed) {
                if (item != null && !item.isBlank()) {
                    cleaned.add(item.trim());
                }
            }
            return cleaned;
        } catch (JsonProcessingException e) {
            return Collections.emptyList();
        }
    }

    public String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize JSON payload", e);
        }
    }

    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }
}
