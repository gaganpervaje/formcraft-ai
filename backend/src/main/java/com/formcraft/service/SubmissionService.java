package com.formcraft.service;

import com.formcraft.dto.SubmissionDtos.AnswerDetailDto;
import com.formcraft.dto.SubmissionDtos.AnswerInputDto;
import com.formcraft.dto.SubmissionDtos.SubmissionSummaryDto;
import com.formcraft.dto.SubmissionDtos.SubmitResponseRequest;
import com.formcraft.entity.Answer;
import com.formcraft.entity.Form;
import com.formcraft.entity.Question;
import com.formcraft.entity.QuestionType;
import com.formcraft.entity.Submission;
import com.formcraft.exception.ValidationException;
import com.formcraft.repository.SubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Validates and persists form submissions tied to respondent emails and question answers.
 */
@Service
public class SubmissionService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final FormService formService;
    private final SubmissionRepository submissionRepository;
    private final JsonCodecHelper jsonCodec;

    public SubmissionService(
            FormService formService,
            SubmissionRepository submissionRepository,
            JsonCodecHelper jsonCodec
    ) {
        this.formService = formService;
        this.submissionRepository = submissionRepository;
        this.jsonCodec = jsonCodec;
    }

    @Transactional
    public SubmissionSummaryDto submitResponse(Long formId, SubmitResponseRequest request) {
        Form form = formService.findFormOrThrow(formId);
        Map<String, String> fieldErrors = new LinkedHashMap<>();

        String email = request.respondentEmail() != null ? request.respondentEmail().trim() : "";
        if (form.isCollectEmail()) {
            if (email.isEmpty()) {
                fieldErrors.put("respondentEmail", "Email address is required");
            } else if (!EMAIL_PATTERN.matcher(email).matches()) {
                fieldErrors.put("respondentEmail", "Please enter a valid email address");
            }
        } else if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            fieldErrors.put("respondentEmail", "Please enter a valid email address");
        }

        Map<Long, Question> formQuestions = new HashMap<>();
        for (Question q : form.getQuestions()) {
            formQuestions.put(q.getId(), q);
        }

        Map<Long, AnswerInputDto> incomingByQuestion = new HashMap<>();
        if (request.answers() != null) {
            for (AnswerInputDto input : request.answers()) {
                if (input.questionId() == null || !formQuestions.containsKey(input.questionId())) {
                    fieldErrors.put("answers", "Submitted answer references an unknown question");
                    continue;
                }
                incomingByQuestion.put(input.questionId(), input);
            }
        }

        Submission submission = new Submission();
        submission.setForm(form);
        submission.setRespondentEmail(email.isEmpty() ? null : email.toLowerCase(Locale.ROOT));

        for (Question question : form.getQuestions()) {
            AnswerInputDto input = incomingByQuestion.get(question.getId());
            String normalizedValue = normalizeAnswerValue(question, input);

            if (question.isRequired() && isAnswerEmpty(question.getType(), normalizedValue)) {
                fieldErrors.put("question_" + question.getId(), "This question is required");
                continue;
            }

            if (!isAnswerEmpty(question.getType(), normalizedValue)) {
                validateTypedValue(question, normalizedValue, fieldErrors);

                Answer answer = new Answer();
                answer.setQuestion(question);
                answer.setAnswerValue(normalizedValue);
                submission.addAnswer(answer);
            }
        }

        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted fields before submitting.", fieldErrors);
        }

        Submission saved = submissionRepository.save(submission);
        return toSummaryDto(saved, form.getQuestions().size());
    }

    @Transactional(readOnly = true)
    public List<SubmissionSummaryDto> listSubmissions(Long formId, String search) {
        Form form = formService.findFormOrThrow(formId);
        int totalQuestions = form.getQuestions().size();
        String query = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";

        return submissionRepository.findByFormIdOrderBySubmittedAtDesc(formId).stream()
                .map(s -> toSummaryDto(s, totalQuestions))
                .filter(dto -> matchesSearch(dto, query))
                .toList();
    }

    public SubmissionSummaryDto toSummaryDto(Submission submission, int totalQuestions) {
        List<AnswerDetailDto> answerDtos = submission.getAnswers().stream()
                .sorted(Comparator.comparingInt(a -> a.getQuestion().getOrderIndex()))
                .map(a -> {
                    Question q = a.getQuestion();
                    List<String> selectedValues = q.getType() == QuestionType.CHECKBOX
                            ? jsonCodec.parseStringList(a.getAnswerValue())
                            : List.of();
                    String displayValue = q.getType() == QuestionType.CHECKBOX
                            ? String.join(", ", selectedValues)
                            : a.getAnswerValue();
                    return new AnswerDetailDto(
                            q.getId(),
                            q.getQuestionText(),
                            q.getType(),
                            q.getOrderIndex(),
                            displayValue,
                            selectedValues
                    );
                })
                .toList();

        return new SubmissionSummaryDto(
                submission.getId(),
                submission.getForm().getId(),
                submission.getRespondentEmail() != null ? submission.getRespondentEmail() : "Anonymous",
                submission.getSubmittedAt(),
                answerDtos.size(),
                totalQuestions,
                answerDtos
        );
    }

    private String normalizeAnswerValue(Question question, AnswerInputDto input) {
        if (input == null) {
            return "";
        }
        if (question.getType() == QuestionType.CHECKBOX) {
            List<String> cleaned = new ArrayList<>();
            if (input.values() != null) {
                for (String v : input.values()) {
                    if (v != null && !v.isBlank()) {
                        cleaned.add(v.trim());
                    }
                }
            } else if (input.value() != null && !input.value().isBlank()) {
                if (input.value().trim().startsWith("[")) {
                    cleaned.addAll(jsonCodec.parseStringList(input.value()));
                } else {
                    cleaned.add(input.value().trim());
                }
            }
            return cleaned.isEmpty() ? "" : jsonCodec.writeJson(cleaned);
        }
        return input.value() != null ? input.value().trim() : "";
    }

    private boolean isAnswerEmpty(QuestionType type, String normalizedValue) {
        if (normalizedValue == null || normalizedValue.isBlank()) {
            return true;
        }
        if (type == QuestionType.CHECKBOX) {
            return jsonCodec.parseStringList(normalizedValue).isEmpty();
        }
        return false;
    }

    private void validateTypedValue(Question question, String normalizedValue, Map<String, String> fieldErrors) {
        String key = "question_" + question.getId();
        if (question.getType() == QuestionType.EMAIL) {
            if (!EMAIL_PATTERN.matcher(normalizedValue).matches()) {
                fieldErrors.put(key, "Please enter a valid email address");
            }
        } else if (question.getType() == QuestionType.RATING_1_TO_5) {
            try {
                int rating = Integer.parseInt(normalizedValue);
                if (rating < 1 || rating > 5) {
                    fieldErrors.put(key, "Rating must be between 1 and 5");
                }
            } catch (NumberFormatException ex) {
                fieldErrors.put(key, "Rating must be a number between 1 and 5");
            }
        }
    }

    private boolean matchesSearch(SubmissionSummaryDto dto, String query) {
        if (query.isEmpty()) {
            return true;
        }
        if (dto.respondentEmail() != null && dto.respondentEmail().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        for (AnswerDetailDto answer : dto.answers()) {
            if (answer.answerValue() != null && answer.answerValue().toLowerCase(Locale.ROOT).contains(query)) {
                return true;
            }
        }
        return false;
    }
}
