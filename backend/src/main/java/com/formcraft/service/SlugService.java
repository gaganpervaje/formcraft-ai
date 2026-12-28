package com.formcraft.service;

import com.formcraft.repository.FormRepository;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Locale;

/**
 * Generates clean URL-safe slugs with collision-free uniqueness against MySQL.
 */
@Service
public class SlugService {

    private static final String SUFFIX_CHARS = "abcdefghijkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final FormRepository formRepository;

    public SlugService(FormRepository formRepository) {
        this.formRepository = formRepository;
    }

    public String generateUniqueSlug(String title) {
        String base = slugify(title);
        if (!formRepository.existsBySlug(base)) {
            return base;
        }
        for (int attempt = 0; attempt < 10; attempt++) {
            String candidate = base + "-" + randomSuffix(5);
            if (!formRepository.existsBySlug(candidate)) {
                return candidate;
            }
        }
        return base + "-" + System.currentTimeMillis();
    }

    public String slugify(String input) {
        if (input == null || input.isBlank()) {
            return "untitled-form";
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        String slug = normalized.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            slug = "untitled-form";
        }
        if (slug.length() > 64) {
            slug = slug.substring(0, 64).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? "untitled-form" : slug;
    }

    private String randomSuffix(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(SUFFIX_CHARS.charAt(RANDOM.nextInt(SUFFIX_CHARS.length())));
        }
        return sb.toString();
    }
}
