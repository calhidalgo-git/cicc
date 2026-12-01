package com.cicc.platform.learning.domain.model.queries;

import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;

public record GetLearningPathByIdQuery(LearningPathId learningPathId) {
    public GetLearningPathByIdQuery {
        if (learningPathId == null) {
            throw new IllegalArgumentException("validation.learning-path.id.positive");
        }
    }
}
