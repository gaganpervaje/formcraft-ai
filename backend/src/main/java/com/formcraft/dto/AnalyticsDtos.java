package com.formcraft.dto;

import com.formcraft.entity.QuestionType;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record DailyCountDto(
            String date,
            long count
    ) {
    }

    public record OptionCountDto(
            String option,
            long count,
            double percentage
    ) {
    }

    public record TextAnswerItemDto(
            Long submissionId,
            String respondentEmail,
            String answerValue,
            Instant submittedAt
    ) {
    }

    public record QuestionBreakdownDto(
            Long questionId,
            String questionText,
            QuestionType type,
            int orderIndex,
            long totalAnswered,
            double responseRate,
            Double averageRating,
            List<OptionCountDto> optionCounts,
            List<TextAnswerItemDto> textResponses
    ) {
    }

    public record FormAnalyticsDto(
            Long formId,
            String formTitle,
            String slug,
            boolean collectEmail,
            long totalResponses,
            double averageCompletionRate,
            List<DailyCountDto> submissionsByDate,
            List<QuestionBreakdownDto> questionBreakdowns,
            List<SubmissionDtos.SubmissionSummaryDto> respondentSummaries
    ) {
    }

    public record GoogleFormsExportPreviewDto(
            boolean supported,
            String status,
            String message,
            Map<String, Object> googleFormsPayload
    ) {
    }
}
