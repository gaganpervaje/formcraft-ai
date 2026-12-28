package com.formcraft.entity;

/**
 * Supported interactive question types across AI generation, builder, public rendering, and analytics.
 */
public enum QuestionType {
    SHORT_TEXT,
    LONG_TEXT,
    MCQ,
    CHECKBOX,
    DROPDOWN,
    RATING_1_TO_5,
    EMAIL;

    public boolean supportsOptions() {
        return this == MCQ || this == CHECKBOX || this == DROPDOWN;
    }

    public boolean isChartable() {
        return supportsOptions() || this == RATING_1_TO_5;
    }
}
