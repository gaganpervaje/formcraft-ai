package com.formcraft.controller;

import com.formcraft.dto.AnalyticsDtos.FormAnalyticsDto;
import com.formcraft.dto.AnalyticsDtos.GoogleFormsExportPreviewDto;
import com.formcraft.dto.SubmissionDtos.SubmissionSummaryDto;
import com.formcraft.dto.SubmissionDtos.SubmitResponseRequest;
import com.formcraft.service.AnalyticsService;
import com.formcraft.service.CsvExportService;
import com.formcraft.service.FormService;
import com.formcraft.service.GoogleFormsExportService;
import com.formcraft.service.SubmissionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/forms/{id}")
public class SubmissionController {

    private final SubmissionService submissionService;
    private final AnalyticsService analyticsService;
    private final CsvExportService csvExportService;
    private final GoogleFormsExportService googleFormsExportService;
    private final FormService formService;

    public SubmissionController(
            SubmissionService submissionService,
            AnalyticsService analyticsService,
            CsvExportService csvExportService,
            GoogleFormsExportService googleFormsExportService,
            FormService formService
    ) {
        this.submissionService = submissionService;
        this.analyticsService = analyticsService;
        this.csvExportService = csvExportService;
        this.googleFormsExportService = googleFormsExportService;
        this.formService = formService;
    }

    @PostMapping("/responses")
    public ResponseEntity<SubmissionSummaryDto> submitResponse(
            @PathVariable Long id,
            @Valid @RequestBody SubmitResponseRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(submissionService.submitResponse(id, request));
    }

    @GetMapping("/responses")
    public List<SubmissionSummaryDto> listResponses(
            @PathVariable Long id,
            @RequestParam(required = false) String search
    ) {
        return submissionService.listSubmissions(id, search);
    }

    @GetMapping("/analytics")
    public FormAnalyticsDto getAnalytics(@PathVariable Long id) {
        return analyticsService.getAnalytics(id);
    }

    @GetMapping("/responses/export")
    public ResponseEntity<byte[]> exportResponsesCsv(@PathVariable Long id) {
        String slug = formService.findFormOrThrow(id).getSlug();
        String csvContent = csvExportService.exportFormSubmissionsCsv(id);
        byte[] bytes = csvContent.getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + slug + "-responses.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bytes);
    }

    @PostMapping("/export/google-forms")
    public GoogleFormsExportPreviewDto exportToGoogleForms(@PathVariable Long id) {
        return googleFormsExportService.exportFormToGoogleForms(id);
    }
}
