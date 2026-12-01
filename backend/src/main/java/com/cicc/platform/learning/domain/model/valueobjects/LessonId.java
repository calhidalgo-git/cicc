package com.cicc.platform.learning.domain.model.valueobjects;

/**
 * Identifier of a lesson, used by the progress records.
 *
 * @param value the id
 */
public record LessonId(Long value) {
    public LessonId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("validation.lesson.id.positive");
        }
    }
}
