package com.formcraft.controller;

import com.formcraft.dto.AiDtos.GenerateFormRequest;
import com.formcraft.dto.AiDtos.GeneratedFormResponse;
import com.formcraft.dto.AiDtos.SuggestQuestionsRequest;
import com.formcraft.dto.AiDtos.SuggestQuestionsResponse;
import com.formcraft.service.GeminiAiService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final GeminiAiService geminiAiService;

    public AiController(GeminiAiService geminiAiService) {
        this.geminiAiService = geminiAiService;
    }

    @PostMapping("/generate-form")
    public GeneratedFormResponse generateForm(@Valid @RequestBody GenerateFormRequest request) {
        return geminiAiService.generateForm(request.prompt());
    }

    @PostMapping("/suggest-questions")
    public SuggestQuestionsResponse suggestQuestions(@Valid @RequestBody SuggestQuestionsRequest request) {
        return geminiAiService.suggestFollowUpQuestions(request);
    }
}
