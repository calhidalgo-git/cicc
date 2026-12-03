package com.cicc.platform.learning.domain.model.commands;

/**
 * Update learning path command.
 *
 * @param learningPathId the id of the path
 * @param title the title, at most 200 characters
 * @param slug the address; the current one is kept when empty. An official course cannot change it
 * @param area the area, at most 20 characters
 * @param description the description
 * @param introHtml the introduction in HTML (sanitized)
 * @param position the order in listings
 */
public record UpdateLearningPathCommand(Long learningPathId, String title, String slug, String area, String description, String introHtml, int position) {
    public UpdateLearningPathCommand {
        if (learningPathId == null || learningPathId <= 0) {
            throw new IllegalArgumentException("validation.learning-path.id.positive");
        }
        LearningPathCommandRules.validate(title, area, description);
    }
}
