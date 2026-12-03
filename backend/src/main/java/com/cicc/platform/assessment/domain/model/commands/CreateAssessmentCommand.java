package com.cicc.platform.assessment.domain.model.commands;

/**
 * Create assessment command.
 *
 * @param title the title
 * @param area the area
 * @param minutes duration, 1 to 240
 * @param passScore percentage to pass, 0 to 100
 * @param maxAttempts finished attempts allowed per person; 0 means no limit
 */
public record CreateAssessmentCommand(String title, String area, int minutes, int passScore, int maxAttempts) {
    public CreateAssessmentCommand {
        AssessmentCommandRules.validate(title, area, minutes, passScore, maxAttempts);
    }
}
