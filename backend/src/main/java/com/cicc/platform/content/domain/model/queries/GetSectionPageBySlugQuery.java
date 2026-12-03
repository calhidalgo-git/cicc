package com.cicc.platform.content.domain.model.queries;

public record GetSectionPageBySlugQuery(String slug) {
    public GetSectionPageBySlugQuery {
        if (slug == null || slug.isBlank()) {
            throw new IllegalArgumentException("validation.section-page.slug.blank");
        }
    }
}
