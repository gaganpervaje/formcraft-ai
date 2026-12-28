package com.formcraft.service;

import com.formcraft.dto.FormDtos.FormDetailDto;
import com.formcraft.dto.FormDtos.FormSummaryDto;
import com.formcraft.dto.FormDtos.QuestionDto;
import com.formcraft.dto.FormDtos.SaveFormRequest;
import com.formcraft.entity.Form;
import com.formcraft.entity.Question;
import com.formcraft.entity.QuestionType;
import com.formcraft.exception.ResourceNotFoundException;
import com.formcraft.exception.ValidationException;
import com.formcraft.repository.FormRepository;
import com.formcraft.repository.SubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CRUD service managing forms, ordered questions, and persisted Canva-style themes.
 */
@Service
public class FormService {

    private final FormRepository formRepository;
    private final SubmissionRepository submissionRepository;
    private final SlugService slugService;
    private final JsonCodecHelper jsonCodec;

    public FormService(
            FormRepository formRepository,
            SubmissionRepository submissionRepository,
            SlugService slugService,
            JsonCodecHelper jsonCodec
    ) {
        this.formRepository = formRepository;
        this.submissionRepository = submissionRepository;
        this.slugService = slugService;
        this.jsonCodec = jsonCodec;
    }

    @Transactional(readOnly = true)
    public List<FormSummaryDto> listForms() {
        return formRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(form -> new FormSummaryDto(
                        form.getId(),
                        form.getSlug(),
                        form.getTitle(),
                        form.getDescription(),
                        form.isCollectEmail(),
                        form.getThemeJson(),
                        form.getQuestions().size(),
                        submissionRepository.countByFormId(form.getId()),
                        form.getCreatedAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public FormDetailDto getFormById(Long id) {
        Form form = findFormOrThrow(id);
        return toDetailDto(form);
    }

    @Transactional(readOnly = true)
    public FormDetailDto getFormBySlug(String slug) {
        Form form = formRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Form not found for slug: " + slug));
        return toDetailDto(form);
    }

    @Transactional
    public FormDetailDto createForm(SaveFormRequest request) {
        validateFormRequest(request);

        Form form = new Form();
        form.setTitle(request.title().trim());
        form.setDescription(trimToNull(request.description()));
        form.setSlug(slugService.generateUniqueSlug(request.title()));
        form.setCollectEmail(request.collectEmail() == null || request.collectEmail());
        form.setThemeJson(resolveThemeJson(request.themeJson()));

        List<QuestionDto> incomingQuestions = request.questions() != null ? request.questions() : List.of();
        for (int i = 0; i < incomingQuestions.size(); i++) {
            Question question = buildNewQuestion(incomingQuestions.get(i), i);
            form.addQuestion(question);
        }

        Form saved = formRepository.save(form);
        return toDetailDto(saved);
    }

    @Transactional
    public FormDetailDto updateForm(Long id, SaveFormRequest request) {
        validateFormRequest(request);
        Form form = findFormOrThrow(id);

        form.setTitle(request.title().trim());
        form.setDescription(trimToNull(request.description()));
        if (request.collectEmail() != null) {
            form.setCollectEmail(request.collectEmail());
        }
        if (request.themeJson() != null && !request.themeJson().isBlank()) {
            form.setThemeJson(request.themeJson().trim());
        }

        syncQuestions(form, request.questions() != null ? request.questions() : List.of());

        Form saved = formRepository.save(form);
        return toDetailDto(saved);
    }

    @Transactional
    public void deleteForm(Long id) {
        Form form = findFormOrThrow(id);
        formRepository.delete(form);
    }

    public Form findFormOrThrow(Long id) {
        return formRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Form not found with id: " + id));
    }

    private void syncQuestions(Form form, List<QuestionDto> incoming) {
        Map<Long, Question> existingById = new HashMap<>();
        for (Question existing : form.getQuestions()) {
            if (existing.getId() != null) {
                existingById.put(existing.getId(), existing);
            }
        }

        Set<Long> retainedIds = new HashSet<>();
        List<Question> orderedResult = new ArrayList<>();

        for (int i = 0; i < incoming.size(); i++) {
            QuestionDto dto = incoming.get(i);
            if (dto.id() != null && existingById.containsKey(dto.id())) {
                Question managed = existingById.get(dto.id());
                applyQuestionFields(managed, dto, i);
                retainedIds.add(dto.id());
                orderedResult.add(managed);
            } else {
                Question created = buildNewQuestion(dto, i);
                created.setForm(form);
                orderedResult.add(created);
            }
        }

        // Remove deleted questions while keeping managed IDs intact so existing Answers stay linked.
        form.getQuestions().removeIf(q -> q.getId() != null && !retainedIds.contains(q.getId()));
        form.getQuestions().clear();
        form.getQuestions().addAll(orderedResult);
    }

    private Question buildNewQuestion(QuestionDto dto, int index) {
        Question question = new Question();
        applyQuestionFields(question, dto, index);
        return question;
    }

    private void applyQuestionFields(Question question, QuestionDto dto, int index) {
        question.setQuestionText(dto.questionText().trim());
        question.setType(dto.type());
        question.setRequired(dto.required());
        question.setOrderIndex(index);

        if (dto.type().supportsOptions()) {
            List<String> sanitized = sanitizeOptions(dto.options());
            question.setOptionsJson(jsonCodec.writeJson(sanitized));
        } else {
            question.setOptionsJson("[]");
        }
    }

    private void validateFormRequest(SaveFormRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        if (request.title() == null || request.title().isBlank()) {
            fieldErrors.put("title", "Form title is required");
        }

        if (request.questions() != null) {
            for (int i = 0; i < request.questions().size(); i++) {
                QuestionDto q = request.questions().get(i);
                if (q.questionText() == null || q.questionText().isBlank()) {
                    fieldErrors.put("questions[" + i + "].questionText", "Question text cannot be blank");
                }
                if (q.type() == null) {
                    fieldErrors.put("questions[" + i + "].type", "Question type is required");
                } else if (q.type().supportsOptions() && sanitizeOptions(q.options()).isEmpty()) {
                    fieldErrors.put("questions[" + i + "].options",
                            "Choice-based question must include at least one option");
                }
            }
        }

        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Invalid form configuration", fieldErrors);
        }
    }

    private List<String> sanitizeOptions(List<String> options) {
        if (options == null) {
            return List.of();
        }
        List<String> cleaned = new ArrayList<>();
        for (String opt : options) {
            if (opt != null && !opt.isBlank()) {
                cleaned.add(opt.trim());
            }
        }
        return cleaned;
    }

    private String resolveThemeJson(String themeJson) {
        if (themeJson == null || themeJson.isBlank()) {
            return JsonCodecHelper.DEFAULT_THEME_JSON.trim();
        }
        return themeJson.trim();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public FormDetailDto toDetailDto(Form form) {
        List<QuestionDto> questionDtos = form.getQuestions().stream()
                .map(q -> new QuestionDto(
                        q.getId(),
                        q.getQuestionText(),
                        q.getType(),
                        q.isRequired(),
                        q.getType().supportsOptions() ? jsonCodec.parseStringList(q.getOptionsJson()) : List.of(),
                        q.getOrderIndex()
                ))
                .toList();

        return new FormDetailDto(
                form.getId(),
                form.getSlug(),
                form.getTitle(),
                form.getDescription(),
                form.isCollectEmail(),
                form.getThemeJson(),
                form.getCreatedAt(),
                questionDtos
        );
    }
}
