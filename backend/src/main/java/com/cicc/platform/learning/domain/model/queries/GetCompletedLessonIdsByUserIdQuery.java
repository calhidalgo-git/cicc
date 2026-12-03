package com.cicc.platform.learning.domain.model.queries;

import com.cicc.platform.learning.domain.model.valueobjects.UserId;

/**
 * Ids of the lessons a user completed.
 */
public record GetCompletedLessonIdsByUserIdQuery(UserId userId) {
    public GetCompletedLessonIdsByUserIdQuery {
        if (userId == null) {
            throw new IllegalArgumentException("validation.user.id.positive");
        }
    }
}
