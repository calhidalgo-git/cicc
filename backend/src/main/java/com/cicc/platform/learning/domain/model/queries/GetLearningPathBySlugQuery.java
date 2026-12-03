package com.cicc.platform.learning.domain.model.queries;

import com.cicc.platform.learning.domain.model.valueobjects.Slug;

public record GetLearningPathBySlugQuery(Slug slug) {
    public GetLearningPathBySlugQuery {
        if (slug == null) {
            throw new IllegalArgumentException("validation.learning-path.slug.blank");
        }
    }
}
