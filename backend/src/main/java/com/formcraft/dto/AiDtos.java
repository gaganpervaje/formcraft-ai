package com.formcraft.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.formcraft.entity.QuestionType;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public final class AiDtos {

    private AiDtos() {
    }

    public record GenerateFormRequest(
            @NotBlank(message = "Please describe the form you want to generate")
            String prompt
    ) {
    }

    public record ExistingQuestionInput(
            String questionText,
            String type
    ) {
    }

    public record SuggestQuestionsRequest(
            @NotBlank(message = "Form title is required to suggest follow-up questions")
            String title,
            String description,
            List<ExistingQuestionInput> existingQuestions
    ) {
    }

    public record GeneratedQuestionDto(
            String questionText,
            QuestionType type,
            @JsonAlias("isRequired")
            boolean required,
            List<String> options
    ) {
    }

    public record GeneratedFormResponse(
            String title,
            String description,
            List<GeneratedQuestionDto> questions,
            String model
    ) {
    }

    public record SuggestQuestionsResponse(
            List<GeneratedQuestionDto> questions,
            String model
    ) {
    }
}
