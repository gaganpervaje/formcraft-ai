package com.formcraft.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.formcraft.dto.AiDtos.ExistingQuestionInput;
import com.formcraft.dto.AiDtos.GeneratedFormResponse;
import com.formcraft.dto.AiDtos.GeneratedQuestionDto;
import com.formcraft.dto.AiDtos.SuggestQuestionsRequest;
import com.formcraft.dto.AiDtos.SuggestQuestionsResponse;
import com.formcraft.entity.QuestionType;
import com.formcraft.exception.AiServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Integrates with the Google Gemini REST API using few-shot system prompts and strict JSON schema output.
 */
@Service
public class GeminiAiService {

    private static final String GENERATE_FORM_SYSTEM_PROMPT = """
            You are FormCraft AI, an expert UX form designer and survey architect.
            Convert any natural-language user prompt into a well-structured, high-conversion digital form.

            STRICT OUTPUT RULES:
            1. Return ONLY valid JSON matching this exact object shape:
               {
                 "title": "string",
                 "description": "string",
                 "questions": [
                   {
                     "questionText": "string",
                     "type": "SHORT_TEXT | LONG_TEXT | MCQ | CHECKBOX | DROPDOWN | RATING_1_TO_5 | EMAIL",
                     "required": true,
                     "options": ["string"]
                   }
                 ]
               }
            2. Allowed values for "type" are strictly:
               - SHORT_TEXT (names, URLs, short answers)
               - LONG_TEXT (feedback, project pitches, explanations)
               - MCQ (single-choice radio options)
               - CHECKBOX (multi-select checkboxes)
               - DROPDOWN (compact single-choice select list)
               - RATING_1_TO_5 (1 to 5 star satisfaction/confidence scale)
               - EMAIL (email address validation)
            3. For MCQ, CHECKBOX, and DROPDOWN, "options" MUST contain 3 to 6 concise, realistic choices.
            4. For SHORT_TEXT, LONG_TEXT, RATING_1_TO_5, and EMAIL, "options" MUST be an empty array [].
            5. Include 5 to 8 thoughtful questions with varied types appropriate for the prompt. Do not add a duplicate primary email field if the form already collects email separately, unless asking for a teammate/manager email.

            FEW-SHOT EXAMPLES:

            Example Input 1: "College hackathon registration form"
            Example Output 1:
            {
              "title": "Campus Innovation Hackathon Registration",
              "description": "Register your team, choose your competition track, and let us know what you plan to build over the 36-hour sprint.",
              "questions": [
                {
                  "questionText": "Full Name",
                  "type": "SHORT_TEXT",
                  "required": true,
                  "options": []
                },
                {
                  "questionText": "Preferred Competition Track",
                  "type": "DROPDOWN",
                  "required": true,
                  "options": ["AI & Autonomous Agents", "FinTech & Security", "Climate & Sustainability", "Open Innovation"]
                },
                {
                  "questionText": "Hackathon Experience Level",
                  "type": "MCQ",
                  "required": true,
                  "options": ["First-time Hacker", "1-3 Hackathons", "4+ Hackathons"]
                },
                {
                  "questionText": "Technologies You Plan to Use",
                  "type": "CHECKBOX",
                  "required": true,
                  "options": ["Angular / React", "Spring Boot / Java", "Python / FastAPI", "MySQL / PostgreSQL", "Gemini AI API"]
                },
                {
                  "questionText": "How confident are you about shipping a working demo?",
                  "type": "RATING_1_TO_5",
                  "required": true,
                  "options": []
                },
                {
                  "questionText": "Briefly describe your project idea or problem statement",
                  "type": "LONG_TEXT",
                  "required": true,
                  "options": []
                }
              ]
            }

            Example Input 2: "Post-event attendee feedback survey"
            Example Output 2:
            {
              "title": "Event Experience & Feedback Survey",
              "description": "Thank you for attending! Share honest feedback to help us improve future workshops and sessions.",
              "questions": [
                {
                  "questionText": "How would you rate the overall event experience?",
                  "type": "RATING_1_TO_5",
                  "required": true,
                  "options": []
                },
                {
                  "questionText": "Which session format did you enjoy most?",
                  "type": "MCQ",
                  "required": true,
                  "options": ["Keynote Talks", "Hands-on Workshops", "Panel Q&A", "Networking Lounge"]
                },
                {
                  "questionText": "Which topics would you like covered next time?",
                  "type": "CHECKBOX",
                  "required": false,
                  "options": ["Generative AI Engineering", "System Design", "Product & UX Craft", "Career Mentorship"]
                },
                {
                  "questionText": "How did you hear about this event?",
                  "type": "DROPDOWN",
                  "required": false,
                  "options": ["Campus Newsletter", "LinkedIn / X", "Friend or Colleague", "Community Discord"]
                },
                {
                  "questionText": "What is one thing we could improve for the next edition?",
                  "type": "LONG_TEXT",
                  "required": false,
                  "options": []
                }
              ]
            }
            """;

    private static final String SUGGEST_QUESTIONS_SYSTEM_PROMPT = """
            You are FormCraft AI, an intelligent form co-pilot.
            Given an existing form's title, description, and current questions, suggest 3 to 5 high-value, non-duplicate follow-up questions that complement the existing form.

            STRICT OUTPUT RULES:
            1. Return ONLY valid JSON matching:
               {
                 "questions": [
                   {
                     "questionText": "string",
                     "type": "SHORT_TEXT | LONG_TEXT | MCQ | CHECKBOX | DROPDOWN | RATING_1_TO_5 | EMAIL",
                     "required": false,
                     "options": ["string"]
                   }
                 ]
               }
            2. Return between 3 and 5 questions.
            3. NEVER repeat or closely paraphrase any question already present in existingQuestions.
            4. Populate "options" with 3-5 realistic options ONLY for MCQ, CHECKBOX, and DROPDOWN; use [] for all other types.

            FEW-SHOT EXAMPLE:
            Input:
            Title: "Campus Innovation Hackathon Registration"
            Existing questions: ["Full Name (SHORT_TEXT)", "Preferred Competition Track (DROPDOWN)"]
            Output:
            {
              "questions": [
                {
                  "questionText": "T-Shirt Size for Swag Kit",
                  "type": "DROPDOWN",
                  "required": true,
                  "options": ["XS", "S", "M", "L", "XL"]
                },
                {
                  "questionText": "Dietary Preferences or Allergies",
                  "type": "CHECKBOX",
                  "required": false,
                  "options": ["Vegetarian", "Vegan", "Gluten-Free", "Nut-Free", "No Restrictions"]
                },
                {
                  "questionText": "Teammate Contact Email (if registering with a partner)",
                  "type": "EMAIL",
                  "required": false,
                  "options": []
                },
                {
                  "questionText": "How excited are you for the mentor office hours?",
                  "type": "RATING_1_TO_5",
                  "required": false,
                  "options": []
                }
              ]
            }
            """;

    private final RestClient geminiRestClient;
    private final JsonCodecHelper jsonCodec;
    private final String apiKey;
    private final String model;

    public GeminiAiService(
            RestClient geminiRestClient,
            JsonCodecHelper jsonCodec,
            @Value("${gemini.api-key:}") String apiKey,
            @Value("${gemini.model:gemini-2.5-flash}") String model
    ) {
        this.geminiRestClient = geminiRestClient;
        this.jsonCodec = jsonCodec;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = (model != null && !model.isBlank()) ? model.trim() : "gemini-2.5-flash";
    }

    public GeneratedFormResponse generateForm(String prompt) {
        ensureApiKeyConfigured();

        String userPrompt = "Generate a complete form for this request:\n" + prompt.trim();
        Map<String, Object> schema = buildFormResponseSchema();
        JsonNode json = callGeminiJson(GENERATE_FORM_SYSTEM_PROMPT, userPrompt, schema);

        String title = nonBlankOrDefault(json.path("title").asText(""), "AI Generated Form");
        String description = json.path("description").asText("");
        List<GeneratedQuestionDto> questions = parseQuestionsNode(json.path("questions"));
        if (questions.isEmpty()) {
            throw new AiServiceException(
                    "Gemini returned a form without any questions. Please try refining your prompt.",
                    HttpStatus.BAD_GATEWAY,
                    "AI_EMPTY_OUTPUT"
            );
        }

        return new GeneratedFormResponse(title, description, questions, model);
    }

    public SuggestQuestionsResponse suggestFollowUpQuestions(SuggestQuestionsRequest request) {
        ensureApiKeyConfigured();

        StringBuilder userMessage = new StringBuilder();
        userMessage.append("Form Title: ").append(request.title().trim()).append('\n');
        if (request.description() != null && !request.description().isBlank()) {
            userMessage.append("Description: ").append(request.description().trim()).append('\n');
        }
        userMessage.append("Existing Questions:\n");
        List<ExistingQuestionInput> existing = request.existingQuestions() != null ? request.existingQuestions() : List.of();
        if (existing.isEmpty()) {
            userMessage.append("- (none yet)\n");
        } else {
            for (int i = 0; i < existing.size(); i++) {
                ExistingQuestionInput item = existing.get(i);
                userMessage.append(i + 1)
                        .append(". ")
                        .append(item.questionText())
                        .append(" [")
                        .append(item.type())
                        .append("]\n");
            }
        }
        userMessage.append("\nSuggest 3 to 5 complementary non-duplicate follow-up questions.");

        Map<String, Object> schema = buildSuggestResponseSchema();
        JsonNode json = callGeminiJson(SUGGEST_QUESTIONS_SYSTEM_PROMPT, userMessage.toString(), schema);

        List<GeneratedQuestionDto> questions = parseQuestionsNode(json.path("questions"));
        if (questions.isEmpty()) {
            throw new AiServiceException(
                    "Gemini did not return any suggested follow-up questions.",
                    HttpStatus.BAD_GATEWAY,
                    "AI_EMPTY_OUTPUT"
            );
        }
        if (questions.size() > 5) {
            questions = questions.subList(0, 5);
        }

        return new SuggestQuestionsResponse(questions, model);
    }

    private void ensureApiKeyConfigured() {
        if (apiKey.isEmpty()) {
            throw new AiServiceException(
                    "GEMINI_API_KEY environment variable is not set. Configure GEMINI_API_KEY on the backend to enable live AI generation.",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "GEMINI_API_KEY_MISSING"
            );
        }
    }

    private JsonNode callGeminiJson(String systemInstruction, String userPrompt, Map<String, Object> responseSchema) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("systemInstruction", Map.of(
                "parts", List.of(Map.of("text", systemInstruction))
        ));
        payload.put("contents", List.of(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", userPrompt))
        )));

        Map<String, Object> generationConfig = new LinkedHashMap<>();
        generationConfig.put("temperature", 0.35);
        generationConfig.put("responseMimeType", "application/json");
        generationConfig.put("responseSchema", responseSchema);
        payload.put("generationConfig", generationConfig);

        try {
            String rawResponse = geminiRestClient.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(String.class);

            JsonNode root = jsonCodec.getObjectMapper().readTree(rawResponse);
            JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            if (textNode.isMissingNode() || textNode.asText("").isBlank()) {
                throw new AiServiceException(
                        "Gemini response did not contain generated text.",
                        HttpStatus.BAD_GATEWAY,
                        "AI_INVALID_RESPONSE"
                );
            }

            String cleanedJson = stripMarkdownFences(textNode.asText());
            return jsonCodec.getObjectMapper().readTree(cleanedJson);
        } catch (RestClientResponseException ex) {
            throw new AiServiceException(
                    "Gemini API request failed (" + ex.getStatusCode().value() + "): " + ex.getResponseBodyAsString(),
                    ex,
                    HttpStatus.BAD_GATEWAY,
                    "GEMINI_API_ERROR"
            );
        } catch (RestClientException ex) {
            throw new AiServiceException(
                    "Could not reach Gemini API: " + ex.getMessage(),
                    ex,
                    HttpStatus.BAD_GATEWAY,
                    "GEMINI_NETWORK_ERROR"
            );
        } catch (AiServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AiServiceException(
                    "Failed to parse structured JSON from Gemini API.",
                    ex,
                    HttpStatus.BAD_GATEWAY,
                    "AI_JSON_PARSE_ERROR"
            );
        }
    }

    private List<GeneratedQuestionDto> parseQuestionsNode(JsonNode arrayNode) {
        if (!arrayNode.isArray()) {
            return List.of();
        }
        List<GeneratedQuestionDto> result = new ArrayList<>();
        for (JsonNode node : arrayNode) {
            String text = node.path("questionText").asText("").trim();
            if (text.isEmpty()) {
                continue;
            }
            QuestionType type = parseQuestionType(node.path("type").asText("SHORT_TEXT"));
            boolean required = node.path("required").asBoolean(false);
            List<String> options = new ArrayList<>();
            if (type.supportsOptions()) {
                JsonNode optsNode = node.path("options");
                if (optsNode.isArray()) {
                    for (JsonNode opt : optsNode) {
                        String val = opt.asText("").trim();
                        if (!val.isEmpty()) {
                            options.add(val);
                        }
                    }
                }
                if (options.isEmpty()) {
                    options = List.of("Option 1", "Option 2", "Option 3");
                }
            }
            result.add(new GeneratedQuestionDto(text, type, required, options));
        }
        return result;
    }

    private QuestionType parseQuestionType(String rawType) {
        if (rawType == null || rawType.isBlank()) {
            return QuestionType.SHORT_TEXT;
        }
        try {
            return QuestionType.valueOf(rawType.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return QuestionType.SHORT_TEXT;
        }
    }

    private String stripMarkdownFences(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline != -1) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private String nonBlankOrDefault(String value, String fallback) {
        return (value != null && !value.isBlank()) ? value.trim() : fallback;
    }

    private Map<String, Object> buildFormResponseSchema() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("title", Map.of("type", "STRING"));
        props.put("description", Map.of("type", "STRING"));
        props.put("questions", buildQuestionsArraySchema());

        return Map.of(
                "type", "OBJECT",
                "properties", props,
                "required", List.of("title", "description", "questions")
        );
    }

    private Map<String, Object> buildSuggestResponseSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of("questions", buildQuestionsArraySchema()),
                "required", List.of("questions")
        );
    }

    private Map<String, Object> buildQuestionsArraySchema() {
        Map<String, Object> qProps = new LinkedHashMap<>();
        qProps.put("questionText", Map.of("type", "STRING"));
        qProps.put("type", Map.of(
                "type", "STRING",
                "enum", List.of("SHORT_TEXT", "LONG_TEXT", "MCQ", "CHECKBOX", "DROPDOWN", "RATING_1_TO_5", "EMAIL")
        ));
        qProps.put("required", Map.of("type", "BOOLEAN"));
        qProps.put("options", Map.of(
                "type", "ARRAY",
                "items", Map.of("type", "STRING")
        ));

        return Map.of(
                "type", "ARRAY",
                "items", Map.of(
                        "type", "OBJECT",
                        "properties", qProps,
                        "required", List.of("questionText", "type", "required", "options")
                )
        );
    }
}
