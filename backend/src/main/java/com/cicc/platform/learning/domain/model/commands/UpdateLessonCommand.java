package com.cicc.platform.learning.domain.model.commands;

/**
 * Update lesson command. The lesson stays in its path and keeps its official mark.
 *
 * @param lessonId the id of the lesson
 * @param title the title, at most 200 characters
 * @param bodyHtml the content in HTML (sanitized)
 * @param body the plain text, used only when there is no HTML
 * @param position the position in the path, unique in it
 */
public record UpdateLessonCommand(Long lessonId, String title, String bodyHtml, String body, int position) {
    public UpdateLessonCommand {
        if (lessonId == null || lessonId <= 0) {
            throw new IllegalArgumentException("validation.lesson.id.positive");
        }
        LessonCommandRules.validate(title, position);
    }
}
