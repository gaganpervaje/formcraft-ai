package com.formcraft.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.formcraft.entity.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class FormDtos {

    private FormDtos() {
    }

    public record QuestionDto(
            Long id,
            @NotBlank(message = "Question text is required")
            String questionText,
            @NotNull(message = "Question type is required")
            QuestionType type,
            @JsonAlias("isRequired")
            boolean required,
            List<String> options,
            Integer orderIndex
    ) {
    }

    public record SaveFormRequest(
            @NotBlank(message = "Form title is required")
            String title,
            String description,
            Boolean collectEmail,
            String themeJson,
            @Valid
            List<QuestionDto> questions
    ) {
    }

    public record FormSummaryDto(
            Long id,
            String slug,
            String title,
            String description,
            boolean collectEmail,
            String themeJson,
            int questionCount,
            long responseCount,
            Instant createdAt
    ) {
    }

    public record FormDetailDto(
            Long id,
            String slug,
            String title,
            String description,
            boolean collectEmail,
            String themeJson,
            Instant createdAt,
            List<QuestionDto> questions
    ) {
    }
}
