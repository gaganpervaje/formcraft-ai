package com.formcraft.controller;

import com.formcraft.dto.FormDtos.FormDetailDto;
import com.formcraft.dto.FormDtos.FormSummaryDto;
import com.formcraft.dto.FormDtos.SaveFormRequest;
import com.formcraft.service.FormService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/forms")
public class FormController {

    private final FormService formService;

    public FormController(FormService formService) {
        this.formService = formService;
    }

    @GetMapping
    public List<FormSummaryDto> listForms() {
        return formService.listForms();
    }

    @PostMapping
    public ResponseEntity<FormDetailDto> createForm(@Valid @RequestBody SaveFormRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(formService.createForm(request));
    }

    @GetMapping("/{id}")
    public FormDetailDto getFormById(@PathVariable Long id) {
        return formService.getFormById(id);
    }

    @GetMapping("/slug/{slug}")
    public FormDetailDto getFormBySlug(@PathVariable String slug) {
        return formService.getFormBySlug(slug);
    }

    @PutMapping("/{id}")
    public FormDetailDto updateForm(@PathVariable Long id, @Valid @RequestBody SaveFormRequest request) {
        return formService.updateForm(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteForm(@PathVariable Long id) {
        formService.deleteForm(id);
        return ResponseEntity.noContent().build();
    }
}
