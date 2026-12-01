package com.cicc.platform.learning.domain.model.commands;

/**
 * Create lesson command.
 *
 * @param learningPathId the path the lesson belongs to
 * @param title the title, at most 200 characters
 * @param bodyHtml the content in HTML (sanitized)
 * @param body the plain text, used only when there is no HTML
 * @param position the position in the path, unique in it
 */
public record CreateLessonCommand(Long learningPathId, String title, String bodyHtml, String body, int position) {
    public CreateLessonCommand {
        if (learningPathId == null || learningPathId <= 0) {
            throw new IllegalArgumentException("validation.learning-path.id.positive");
        }
        LessonCommandRules.validate(title, position);
    }
}
