package com.cicc.platform.learning.domain.model.commands;

/**
 * Validation shared by the create and update learning path commands.
 */
final class LearningPathCommandRules {
    private LearningPathCommandRules() {
    }

    static void validate(String title, String area, String description) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("validation.learning-path.title.blank");
        }
        if (title.length() > 200) {
            throw new IllegalArgumentException("validation.learning-path.title.length");
        }
        if (area == null || area.isBlank()) {
            throw new IllegalArgumentException("validation.learning-path.area.blank");
        }
        if (area.length() > 20) {
            throw new IllegalArgumentException("validation.learning-path.area.length");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("validation.learning-path.description.blank");
        }
    }
}
