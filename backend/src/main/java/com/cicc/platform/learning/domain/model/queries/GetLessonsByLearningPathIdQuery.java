package com.cicc.platform.learning.domain.model.queries;

import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;

/**
 * Lessons of a path, ordered by position.
 */
public record GetLessonsByLearningPathIdQuery(LearningPathId learningPathId) {
    public GetLessonsByLearningPathIdQuery {
        if (learningPathId == null) {
            throw new IllegalArgumentException("validation.learning-path.id.positive");
        }
    }
}
