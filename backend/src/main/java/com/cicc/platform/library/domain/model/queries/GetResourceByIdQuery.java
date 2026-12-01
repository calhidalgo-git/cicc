package com.cicc.platform.library.domain.model.queries;

public record GetResourceByIdQuery(Long resourceId) {
    public GetResourceByIdQuery {
        if (resourceId == null || resourceId <= 0) {
            throw new IllegalArgumentException("validation.resource.id.positive");
        }
    }
}
