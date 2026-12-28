package com.formcraft.service;

import com.formcraft.entity.Answer;
import com.formcraft.entity.Form;
import com.formcraft.entity.Question;
import com.formcraft.entity.QuestionType;
import com.formcraft.entity.Submission;
import com.formcraft.repository.SubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates RFC-4180 compliant CSV exports for all form submissions and answers.
 */
@Service
public class CsvExportService {

    private final FormService formService;
    private final SubmissionRepository submissionRepository;
    private final JsonCodecHelper jsonCodec;

    public CsvExportService(
            FormService formService,
            SubmissionRepository submissionRepository,
            JsonCodecHelper jsonCodec
    ) {
        this.formService = formService;
        this.submissionRepository = submissionRepository;
        this.jsonCodec = jsonCodec;
    }

    @Transactional(readOnly = true)
    public String exportFormSubmissionsCsv(Long formId) {
        Form form = formService.findFormOrThrow(formId);
        List<Question> questions = form.getQuestions();
        List<Submission> submissions = submissionRepository.findByFormIdOrderBySubmittedAtDesc(formId);

        StringBuilder csv = new StringBuilder();
        csv.append("Submission ID,Respondent Email,Submitted At");
        for (Question q : questions) {
            csv.append(',').append(escapeCsv(q.getQuestionText()));
        }
        csv.append("\r\n");

        for (Submission submission : submissions) {
            Map<Long, String> answersByQuestionId = new HashMap<>();
            for (Answer answer : submission.getAnswers()) {
                Question q = answer.getQuestion();
                String formatted = q.getType() == QuestionType.CHECKBOX
                        ? String.join("; ", jsonCodec.parseStringList(answer.getAnswerValue()))
                        : answer.getAnswerValue();
                answersByQuestionId.put(q.getId(), formatted);
            }

            csv.append(submission.getId()).append(',');
            csv.append(escapeCsv(submission.getRespondentEmail() != null ? submission.getRespondentEmail() : "Anonymous")).append(',');
            csv.append(escapeCsv(submission.getSubmittedAt().toString()));
            for (Question q : questions) {
                csv.append(',').append(escapeCsv(answersByQuestionId.getOrDefault(q.getId(), "")));
            }
            csv.append("\r\n");
        }

        return csv.toString();
    }

    private String escapeCsv(String raw) {
        if (raw == null) {
            return "";
        }
        // Guard against spreadsheet formula injection while preserving plain values.
        String safe = raw;
        if (!safe.isEmpty() && (safe.startsWith("=") || safe.startsWith("+") || safe.startsWith("-") || safe.startsWith("@"))) {
            safe = "'" + safe;
        }
        boolean needsQuotes = safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r");
        if (!needsQuotes) {
            return safe;
        }
        return '"' + safe.replace("\"", "\"\"") + '"';
    }
}
