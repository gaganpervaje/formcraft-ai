package com.formcraft;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.formcraft.dto.FormDtos.QuestionDto;
import com.formcraft.dto.FormDtos.SaveFormRequest;
import com.formcraft.dto.SubmissionDtos.AnswerInputDto;
import com.formcraft.dto.SubmissionDtos.SubmitResponseRequest;
import com.formcraft.entity.QuestionType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FormCraftApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void seededFormAndAnalyticsAreLoadedOnStartup() throws Exception {
        mockMvc.perform(get("/api/forms/slug/campus-hackathon-2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", containsString("Global Campus Hackathon 2026")))
                .andExpect(jsonPath("$.questions", hasSize(7)));

        mockMvc.perform(get("/api/forms/1/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalResponses", is(5)))
                .andExpect(jsonPath("$.respondentSummaries", hasSize(5)))
                .andExpect(jsonPath("$.questionBreakdowns", hasSize(7)));
    }

    @Test
    void createUpdateSubmitValidateAndExportFormFlow() throws Exception {
        SaveFormRequest createReq = new SaveFormRequest(
                "Product Launch Waitlist",
                "Join the early access cohort",
                true,
                "{\"preset\":\"minimal-dark\",\"accentColor\":\"#8b5cf6\"}",
                List.of(
                        new QuestionDto(null, "Your Name", QuestionType.SHORT_TEXT, true, List.of(), 0),
                        new QuestionDto(null, "How excited are you?", QuestionType.RATING_1_TO_5, true, List.of(), 1),
                        new QuestionDto(null, "Interested Features", QuestionType.CHECKBOX, false, List.of("AI Builder", "Analytics"), 2)
                )
        );

        MvcResult createdResult = mockMvc.perform(post("/api/forms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug", containsString("product-launch-waitlist")))
                .andReturn();

        var createdNode = objectMapper.readTree(createdResult.getResponse().getContentAsString());
        long formId = createdNode.get("id").asLong();
        long nameQId = createdNode.get("questions").get(0).get("id").asLong();
        long ratingQId = createdNode.get("questions").get(1).get("id").asLong();
        long featureQId = createdNode.get("questions").get(2).get("id").asLong();

        // Missing required email should fail validation with 400
        SubmitResponseRequest invalidSubmit = new SubmitResponseRequest(
                "",
                List.of(new AnswerInputDto(nameQId, "Alex", null))
        );
        mockMvc.perform(post("/api/forms/" + formId + "/responses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidSubmit)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.respondentEmail").exists());

        // Valid response persists cleanly
        SubmitResponseRequest validSubmit = new SubmitResponseRequest(
                "alex.rivera@example.com",
                List.of(
                        new AnswerInputDto(nameQId, "Alex Rivera", null),
                        new AnswerInputDto(ratingQId, "5", null),
                        new AnswerInputDto(featureQId, null, List.of("AI Builder", "Analytics"))
                )
        );
        mockMvc.perform(post("/api/forms/" + formId + "/responses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validSubmit)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.respondentEmail", is("alex.rivera@example.com")));

        // CSV export contains header & respondent email
        mockMvc.perform(get("/api/forms/" + formId + "/responses/export"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("alex.rivera@example.com")))
                .andExpect(content().string(containsString("AI Builder; Analytics")));

        // Google Forms stub returns mapped preview payload
        mockMvc.perform(post("/api/forms/" + formId + "/export/google-forms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supported", is(false)))
                .andExpect(jsonPath("$.googleFormsPayload.items", hasSize(3)));

        // Update form preserves questions & adds another
        SaveFormRequest updateReq = new SaveFormRequest(
                "Product Launch Waitlist v2",
                "Updated description",
                true,
                "{\"preset\":\"classic-white\"}",
                List.of(
                        new QuestionDto(nameQId, "Full Name", QuestionType.SHORT_TEXT, true, List.of(), 0),
                        new QuestionDto(ratingQId, "Excitement Score", QuestionType.RATING_1_TO_5, true, List.of(), 1)
                )
        );
        mockMvc.perform(put("/api/forms/" + formId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions", hasSize(2)));

        // Cleanup with cascade delete
        mockMvc.perform(delete("/api/forms/" + formId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/forms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void aiEndpointFailsGracefullyWhenGeminiKeyUnset() throws Exception {
        mockMvc.perform(post("/api/ai/generate-form")
                        .header("Origin", "https://formcraft-ai-orpin.vercel.app")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Event feedback survey\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code", is("GEMINI_API_KEY_MISSING")));
    }
}
