package com.cicc.platform.assessment.domain.model.commands;

import java.time.Instant;
import java.util.Map;

/**
 * Save answers command: question id as text, chosen option index as value.
 */
public record SaveAnswersCommand(Long userId, Long attemptId, Map<String, Integer> answers, Instant now) {
    public SaveAnswersCommand {
        if (userId == null || attemptId == null || now == null) {
            throw new IllegalArgumentException("validation.attempt.ids.required");
        }
        if (answers == null) {
            throw new IllegalArgumentException("validation.attempt.answers.invalid");
        }
    }
}
