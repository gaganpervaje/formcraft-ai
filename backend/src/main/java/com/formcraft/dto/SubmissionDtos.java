package com.formcraft.dto;

import com.formcraft.entity.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class SubmissionDtos {

    private SubmissionDtos() {
    }

    public record AnswerInputDto(
            @NotNull(message = "questionId is required")
            Long questionId,
            String value,
            List<String> values
    ) {
    }

    public record SubmitResponseRequest(
            String respondentEmail,
            @Valid
            List<AnswerInputDto> answers
    ) {
    }

    public record AnswerDetailDto(
            Long questionId,
            String questionText,
            QuestionType questionType,
            int orderIndex,
            String answerValue,
            List<String> selectedValues
    ) {
    }

    public record SubmissionSummaryDto(
            Long id,
            Long formId,
            String respondentEmail,
            Instant submittedAt,
            int answeredCount,
            int totalQuestions,
            List<AnswerDetailDto> answers
    ) {
    }
}
