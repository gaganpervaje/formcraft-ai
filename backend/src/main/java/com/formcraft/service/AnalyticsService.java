package com.formcraft.service;

import com.formcraft.dto.AnalyticsDtos.DailyCountDto;
import com.formcraft.dto.AnalyticsDtos.FormAnalyticsDto;
import com.formcraft.dto.AnalyticsDtos.OptionCountDto;
import com.formcraft.dto.AnalyticsDtos.QuestionBreakdownDto;
import com.formcraft.dto.AnalyticsDtos.TextAnswerItemDto;
import com.formcraft.dto.SubmissionDtos.SubmissionSummaryDto;
import com.formcraft.entity.Answer;
import com.formcraft.entity.Form;
import com.formcraft.entity.Question;
import com.formcraft.entity.QuestionType;
import com.formcraft.entity.Submission;
import com.formcraft.repository.SubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Computes aggregated per-question statistics, timeline counts, and respondent email breakdowns.
 */
@Service
public class AnalyticsService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    private final FormService formService;
    private final SubmissionRepository submissionRepository;
    private final SubmissionService submissionService;
    private final JsonCodecHelper jsonCodec;

    public AnalyticsService(
            FormService formService,
            SubmissionRepository submissionRepository,
            SubmissionService submissionService,
            JsonCodecHelper jsonCodec
    ) {
        this.formService = formService;
        this.submissionRepository = submissionRepository;
        this.submissionService = submissionService;
        this.jsonCodec = jsonCodec;
    }

    @Transactional(readOnly = true)
    public FormAnalyticsDto getAnalytics(Long formId) {
        Form form = formService.findFormOrThrow(formId);
        List<Submission> submissions = submissionRepository.findByFormIdOrderBySubmittedAtDesc(formId);
        long totalResponses = submissions.size();
        int totalQuestions = form.getQuestions().size();

        Map<Long, List<AnswerWithMeta>> answersByQuestion = new LinkedHashMap<>();
        for (Question q : form.getQuestions()) {
            answersByQuestion.put(q.getId(), new ArrayList<>());
        }

        Map<String, Long> countsByDate = new TreeMap<>();
        double completionSum = 0.0;
        List<SubmissionSummaryDto> respondentSummaries = new ArrayList<>();

        for (Submission submission : submissions) {
            String day = DATE_FORMATTER.format(submission.getSubmittedAt());
            countsByDate.merge(day, 1L, Long::sum);

            if (totalQuestions > 0) {
                completionSum += (submission.getAnswers().size() * 100.0) / totalQuestions;
            }

            for (Answer answer : submission.getAnswers()) {
                List<AnswerWithMeta> bucket = answersByQuestion.get(answer.getQuestion().getId());
                if (bucket != null) {
                    bucket.add(new AnswerWithMeta(
                            submission.getId(),
                            submission.getRespondentEmail() != null ? submission.getRespondentEmail() : "Anonymous",
                            submission.getSubmittedAt(),
                            answer.getAnswerValue()
                    ));
                }
            }

            respondentSummaries.add(submissionService.toSummaryDto(submission, totalQuestions));
        }

        double averageCompletionRate = (totalResponses > 0 && totalQuestions > 0)
                ? roundOneDecimal(completionSum / totalResponses)
                : 0.0;

        List<DailyCountDto> timeline = countsByDate.entrySet().stream()
                .map(e -> new DailyCountDto(e.getKey(), e.getValue()))
                .toList();

        List<QuestionBreakdownDto> breakdowns = form.getQuestions().stream()
                .map(q -> buildQuestionBreakdown(q, answersByQuestion.getOrDefault(q.getId(), List.of()), totalResponses))
                .toList();

        return new FormAnalyticsDto(
                form.getId(),
                form.getTitle(),
                form.getSlug(),
                form.isCollectEmail(),
                totalResponses,
                averageCompletionRate,
                timeline,
                breakdowns,
                respondentSummaries
        );
    }

    private QuestionBreakdownDto buildQuestionBreakdown(
            Question question,
            List<AnswerWithMeta> items,
            long totalResponses
    ) {
        long totalAnswered = items.size();
        double responseRate = totalResponses > 0 ? roundOneDecimal((totalAnswered * 100.0) / totalResponses) : 0.0;

        if (question.getType() == QuestionType.RATING_1_TO_5) {
            return buildRatingBreakdown(question, items, totalAnswered, responseRate);
        }
        if (question.getType().supportsOptions()) {
            return buildChoiceBreakdown(question, items, totalAnswered, responseRate);
        }

        List<TextAnswerItemDto> textResponses = items.stream()
                .map(item -> new TextAnswerItemDto(
                        item.submissionId(),
                        item.respondentEmail(),
                        item.answerValue(),
                        item.submittedAt()
                ))
                .toList();

        return new QuestionBreakdownDto(
                question.getId(),
                question.getQuestionText(),
                question.getType(),
                question.getOrderIndex(),
                totalAnswered,
                responseRate,
                null,
                List.of(),
                textResponses
        );
    }

    private QuestionBreakdownDto buildRatingBreakdown(
            Question question,
            List<AnswerWithMeta> items,
            long totalAnswered,
            double responseRate
    ) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (int star = 1; star <= 5; star++) {
            counts.put(String.valueOf(star), 0L);
        }

        long sum = 0;
        long validCount = 0;
        for (AnswerWithMeta item : items) {
            try {
                int rating = Integer.parseInt(item.answerValue().trim());
                if (rating >= 1 && rating <= 5) {
                    counts.merge(String.valueOf(rating), 1L, Long::sum);
                    sum += rating;
                    validCount++;
                }
            } catch (NumberFormatException ignored) {
            }
        }

        Double average = validCount > 0 ? roundOneDecimal((double) sum / validCount) : null;
        long denominator = validCount > 0 ? validCount : totalAnswered;
        List<OptionCountDto> optionCounts = toOptionCounts(counts, denominator);

        return new QuestionBreakdownDto(
                question.getId(),
                question.getQuestionText(),
                question.getType(),
                question.getOrderIndex(),
                totalAnswered,
                responseRate,
                average,
                optionCounts,
                List.of()
        );
    }

    private QuestionBreakdownDto buildChoiceBreakdown(
            Question question,
            List<AnswerWithMeta> items,
            long totalAnswered,
            double responseRate
    ) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String configured : jsonCodec.parseStringList(question.getOptionsJson())) {
            counts.put(configured, 0L);
        }

        for (AnswerWithMeta item : items) {
            if (question.getType() == QuestionType.CHECKBOX) {
                for (String selected : jsonCodec.parseStringList(item.answerValue())) {
                    counts.merge(selected, 1L, Long::sum);
                }
            } else if (item.answerValue() != null && !item.answerValue().isBlank()) {
                counts.merge(item.answerValue().trim(), 1L, Long::sum);
            }
        }

        List<OptionCountDto> optionCounts = toOptionCounts(counts, totalAnswered);
        return new QuestionBreakdownDto(
                question.getId(),
                question.getQuestionText(),
                question.getType(),
                question.getOrderIndex(),
                totalAnswered,
                responseRate,
                null,
                optionCounts,
                List.of()
        );
    }

    private List<OptionCountDto> toOptionCounts(Map<String, Long> counts, long denominator) {
        return counts.entrySet().stream()
                .map(entry -> {
                    double pct = denominator > 0 ? roundOneDecimal((entry.getValue() * 100.0) / denominator) : 0.0;
                    return new OptionCountDto(entry.getKey(), entry.getValue(), pct);
                })
                .toList();
    }

    private double roundOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private record AnswerWithMeta(
            Long submissionId,
            String respondentEmail,
            java.time.Instant submittedAt,
            String answerValue
    ) {
    }
}
