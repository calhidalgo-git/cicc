package com.cicc.platform.assessment.domain.model.commands;

final class AssessmentCommandRules {
    private AssessmentCommandRules() {
    }

    static void validate(String title, String area, int minutes, int passScore, int maxAttempts) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("validation.assessment.title.blank");
        }
        if (title.length() > 200) {
            throw new IllegalArgumentException("validation.assessment.title.length");
        }
        if (area == null || area.isBlank()) {
            throw new IllegalArgumentException("validation.assessment.area.blank");
        }
        if (area.length() > 20) {
            throw new IllegalArgumentException("validation.assessment.area.length");
        }
        if (minutes < 1 || minutes > 240) {
            throw new IllegalArgumentException("validation.assessment.minutes.range");
        }
        if (passScore < 0 || passScore > 100) {
            throw new IllegalArgumentException("validation.assessment.pass-score.range");
        }
        if (maxAttempts < 0) {
            throw new IllegalArgumentException("validation.assessment.max-attempts.negative");
        }
    }
}
