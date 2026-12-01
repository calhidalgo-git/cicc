package com.cicc.platform.learning.domain.model.commands;

/**
 * Validation shared by the create and update lesson commands.
 */
final class LessonCommandRules {
    private LessonCommandRules() {
    }

    static void validate(String title, int position) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("validation.lesson.title.blank");
        }
        if (title.length() > 200) {
            throw new IllegalArgumentException("validation.lesson.title.length");
        }
        if (position < 0) {
            throw new IllegalArgumentException("validation.lesson.position.negative");
        }
    }
}
