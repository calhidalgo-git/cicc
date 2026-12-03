package com.cicc.platform.learning.domain.model.queries;

import com.cicc.platform.learning.domain.model.valueobjects.LessonId;

public record GetLessonByIdQuery(LessonId lessonId) {
    public GetLessonByIdQuery {
        if (lessonId == null) {
            throw new IllegalArgumentException("validation.lesson.id.positive");
        }
    }
}
