package com.cicc.platform.assessment.domain.model.commands;

import java.time.Instant;

/**
 * Closes and grades every open attempt whose deadline has passed (close_expired in T07).
 */
public record CloseExpiredAttemptsCommand(Instant now) {
    public CloseExpiredAttemptsCommand {
        if (now == null) {
            throw new IllegalArgumentException("validation.attempt.ids.required");
        }
    }
}
