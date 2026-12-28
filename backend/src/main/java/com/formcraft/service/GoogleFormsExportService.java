package com.formcraft.service;

import com.formcraft.dto.AnalyticsDtos.GoogleFormsExportPreviewDto;
import com.formcraft.entity.Form;
import com.formcraft.entity.Question;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Placeholder service stub demonstrating how a FormCraft form maps to the Google Forms API v1 batchUpdate schema.
 */
@Service
public class GoogleFormsExportService {

    private final FormService formService;
    private final JsonCodecHelper jsonCodec;

    public GoogleFormsExportService(FormService formService, JsonCodecHelper jsonCodec) {
        this.formService = formService;
        this.jsonCodec = jsonCodec;
    }

    @Transactional(readOnly = true)
    public GoogleFormsExportPreviewDto exportFormToGoogleForms(Long formId) {
        Form form = formService.findFormOrThrow(formId);

        Map<String, Object> info = new LinkedHashMap<>();
        info.put("title", form.getTitle());
        info.put("documentTitle", form.getTitle());

        List<Map<String, Object>> items = new ArrayList<>();
        for (Question q : form.getQuestions()) {
            Map<String, Object> questionDef = new LinkedHashMap<>();
            questionDef.put("required", q.isRequired());

            switch (q.getType()) {
                case SHORT_TEXT, EMAIL -> questionDef.put("textQuestion", Map.of("paragraph", false));
                case LONG_TEXT -> questionDef.put("textQuestion", Map.of("paragraph", true));
                case MCQ, DROPDOWN, CHECKBOX -> {
                    String googleType = switch (q.getType()) {
                        case MCQ -> "RADIO";
                        case DROPDOWN -> "DROP_DOWN";
                        case CHECKBOX -> "CHECKBOX";
                        default -> "RADIO";
                    };
                    List<Map<String, String>> options = jsonCodec.parseStringList(q.getOptionsJson()).stream()
                            .map(opt -> Map.of("value", opt))
                            .toList();
                    questionDef.put("choiceQuestion", Map.of("type", googleType, "options", options));
                }
                case RATING_1_TO_5 -> questionDef.put("scaleQuestion", Map.of("low", 1, "high", 5));
            }

            items.add(Map.of(
                    "title", q.getQuestionText(),
                    "questionItem", Map.of("question", questionDef)
            ));
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("info", info);
        payload.put("description", form.getDescription());
        payload.put("items", items);

        return new GoogleFormsExportPreviewDto(
                false,
                "NOT_CONFIGURED",
                "Google Forms API export stub ready. Connect Google OAuth2 credentials (forms.body scope) to push this mapped payload to https://forms.googleapis.com/v1/forms.",
                payload
        );
    }
}
