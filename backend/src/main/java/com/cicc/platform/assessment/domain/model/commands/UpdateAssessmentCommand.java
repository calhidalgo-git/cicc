package com.cicc.platform.assessment.domain.model.commands;

public record UpdateAssessmentCommand(Long assessmentId, String title, String area, int minutes, int passScore, int maxAttempts) {
    public UpdateAssessmentCommand {
        if (assessmentId == null || assessmentId <= 0) {
            throw new IllegalArgumentException("validation.assessment.id.positive");
        }
        AssessmentCommandRules.validate(title, area, minutes, passScore, maxAttempts);
    }
}
