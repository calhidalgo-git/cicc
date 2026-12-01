package com.cicc.platform.library.domain.model.queries;

public record GetResourceVersionByIdQuery(Long versionId) {
    public GetResourceVersionByIdQuery {
        if (versionId == null || versionId <= 0) {
            throw new IllegalArgumentException("validation.resource-version.id.positive");
        }
    }
}
