package com.cicc.platform.assessment.domain.model.commands;

import java.time.Instant;

/**
 * Start attempt command. When the person already has an open attempt it is returned instead.
 */
public record StartAttemptCommand(Long userId, Long assessmentId, Instant now) {
    public StartAttemptCommand {
        if (userId == null || assessmentId == null || now == null) {
            throw new IllegalArgumentException("validation.attempt.ids.required");
        }
    }
}
