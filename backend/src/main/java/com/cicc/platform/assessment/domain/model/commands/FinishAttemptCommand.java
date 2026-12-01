package com.cicc.platform.assessment.domain.model.commands;

public record FinishAttemptCommand(Long userId, Long attemptId) {
    public FinishAttemptCommand {
        if (userId == null || attemptId == null) {
            throw new IllegalArgumentException("validation.attempt.ids.required");
        }
    }
}
