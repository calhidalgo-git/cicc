package com.cicc.platform.learning.domain.model.commands;

/**
 * Command to move a lesson to another learning path. The progress of the people goes with it,
 * because it points to the lesson, not to the path.
 *
 * @param lessonId the lesson to move
 * @param learningPathId the path it goes to
 * @param position its position in that path, unique in it
 */
public record MoveLessonCommand(Long lessonId, Long learningPathId, int position) {
    public MoveLessonCommand {
        if (lessonId == null || lessonId <= 0) {
            throw new IllegalArgumentException("validation.lesson.id.positive");
        }
        if (learningPathId == null || learningPathId <= 0) {
            throw new IllegalArgumentException("validation.lesson.learning-path.positive");
        }
        if (position < 0) {
            throw new IllegalArgumentException("validation.lesson.position.negative");
        }
    }
}
