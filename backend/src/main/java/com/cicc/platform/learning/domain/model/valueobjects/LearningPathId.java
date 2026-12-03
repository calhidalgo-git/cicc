package com.cicc.platform.learning.domain.model.valueobjects;

/**
 * Identifier of a learning path, used by other aggregates to reference it (ADR-0008).
 *
 * @param value the id
 */
public record LearningPathId(Long value) {
    public LearningPathId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("validation.learning-path.id.positive");
        }
    }
}
