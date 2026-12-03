package com.cicc.platform.learning.domain.model.commands;

import com.cicc.platform.learning.domain.model.valueobjects.LessonId;
import com.cicc.platform.learning.domain.model.valueobjects.UserId;

/**
 * Complete lesson command: the user marks a lesson as done. Doing it twice changes nothing.
 *
 * @param userId the user
 * @param lessonId the lesson
 */
public record CompleteLessonCommand(UserId userId, LessonId lessonId) {
    public CompleteLessonCommand {
        if (userId == null || lessonId == null) {
            throw new IllegalArgumentException("validation.progress.ids.required");
        }
    }
}
