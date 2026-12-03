package com.cicc.platform.learning.domain.model.valueobjects;

/**
 * Identifier of a user of the iam context. The learning context only keeps the id.
 *
 * @param value the id
 */
public record UserId(Long value) {
    public UserId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("validation.user.id.positive");
        }
    }
}
