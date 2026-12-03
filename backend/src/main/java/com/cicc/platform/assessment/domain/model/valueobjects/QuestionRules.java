package com.cicc.platform.assessment.domain.model.valueobjects;

import java.util.List;

/**
 * The rules of Question.clean() in Django: at least two non blank options, and the correct index
 * must point to one of them.
 */
public final class QuestionRules {
    private QuestionRules() {
    }

    public static void validate(String text, List<String> options, Integer correct, String explanation) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("validation.question.text.blank");
        }
        if (options == null || options.size() < 2 || options.stream().anyMatch(option -> option == null || option.isBlank())) {
            throw new IllegalArgumentException("validation.question.options.invalid");
        }
        if (correct == null || correct < 0 || correct >= options.size()) {
            throw new IllegalArgumentException("validation.question.correct.range");
        }
        if (explanation == null || explanation.isBlank()) {
            throw new IllegalArgumentException("validation.question.explanation.blank");
        }
    }
}
