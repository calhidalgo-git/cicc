package com.cicc.platform.library.domain.model.queries;

/**
 * Versions of a resource ordered by number.
 */
public record GetVersionsByResourceIdQuery(Long resourceId) {
    public GetVersionsByResourceIdQuery {
        if (resourceId == null || resourceId <= 0) {
            throw new IllegalArgumentException("validation.resource.id.positive");
        }
    }
}
