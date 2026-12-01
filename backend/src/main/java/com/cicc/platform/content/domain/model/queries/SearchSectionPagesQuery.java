package com.cicc.platform.content.domain.model.queries;

import java.util.Collection;
import java.util.Set;

/**
 * Pages with theory that contains the text, only among the given sections.
 */
public record SearchSectionPagesQuery(String text, Collection<String> slugs) {
    public SearchSectionPagesQuery {
        slugs = slugs == null ? Set.of() : Set.copyOf(slugs);
    }
}
