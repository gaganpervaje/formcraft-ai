package com.formcraft;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.formcraft.dto.AiDtos.ExistingQuestionInput;
import com.formcraft.dto.AiDtos.GeneratedFormResponse;
import com.formcraft.dto.AiDtos.SuggestQuestionsRequest;
import com.formcraft.dto.AiDtos.SuggestQuestionsResponse;
import com.formcraft.entity.QuestionType;
import com.formcraft.service.GeminiAiService;
import com.formcraft.service.JsonCodecHelper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiAiServiceTest {

    @Test
    void generateFormParsesStructuredGeminiJsonAndSanitizesOptions() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com/v1beta");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        String geminiResponse = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "{\\"title\\":\\"Developer Summit Feedback\\",\\"description\\":\\"Tell us how we did.\\",\\"questions\\":[{\\"questionText\\":\\"Overall rating\\",\\"type\\":\\"RATING_1_TO_5\\",\\"required\\":true,\\"options\\":[\\"Ignored\\"]},{\\"questionText\\":\\"Favorite track\\",\\"type\\":\\"MCQ\\",\\"required\\":true,\\"options\\":[\\"AI\\",\\"Cloud\\",\\"Web\\"]}]}"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        server.expect(requestTo(containsString("/models/gemini-2.5-flash:generateContent")))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-api-key"))
                .andRespond(withSuccess(geminiResponse, MediaType.APPLICATION_JSON));

        GeminiAiService service = new GeminiAiService(
                builder.build(),
                new JsonCodecHelper(new ObjectMapper()),
                "test-api-key",
                "gemini-2.5-flash"
        );

        GeneratedFormResponse result = service.generateForm("Developer summit feedback");
        server.verify();

        assertThat(result.title()).isEqualTo("Developer Summit Feedback");
        assertThat(result.questions()).hasSize(2);
        assertThat(result.questions().get(0).type()).isEqualTo(QuestionType.RATING_1_TO_5);
        assertThat(result.questions().get(0).options()).isEmpty();
        assertThat(result.questions().get(1).type()).isEqualTo(QuestionType.MCQ);
        assertThat(result.questions().get(1).options()).containsExactly("AI", "Cloud", "Web");
    }

    @Test
    void suggestFollowUpQuestionsCapsAtFiveAndStripsMarkdownFences() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com/v1beta");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        String fencedJson = """
                ```json
                {
                  "questions": [
                    {"questionText": "Team Size", "type": "DROPDOWN", "required": true, "options": ["1", "2", "3-4"]},
                    {"questionText": "Dietary Notes", "type": "SHORT_TEXT", "required": false, "options": []},
                    {"questionText": "Mentor Email", "type": "EMAIL", "required": false, "options": []}
                  ]
                }
                ```
                """;
        String geminiResponse = new ObjectMapper().valueToTree(
                java.util.Map.of("candidates", List.of(
                        java.util.Map.of("content", java.util.Map.of(
                                "parts", List.of(java.util.Map.of("text", fencedJson))
                        ))
                ))
        ).toString();

        server.expect(requestTo(containsString("/models/gemini-2.5-flash:generateContent")))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(geminiResponse, MediaType.APPLICATION_JSON));

        GeminiAiService service = new GeminiAiService(
                builder.build(),
                new JsonCodecHelper(new ObjectMapper()),
                "test-api-key",
                "gemini-2.5-flash"
        );

        SuggestQuestionsResponse suggested = service.suggestFollowUpQuestions(
                new SuggestQuestionsRequest(
                        "Hackathon Registration",
                        "Register your team",
                        List.of(new ExistingQuestionInput("Full Name", "SHORT_TEXT"))
                )
        );
        server.verify();

        assertThat(suggested.questions()).hasSize(3);
        assertThat(suggested.questions().get(0).type()).isEqualTo(QuestionType.DROPDOWN);
        assertThat(suggested.questions().get(2).type()).isEqualTo(QuestionType.EMAIL);
    }
}
