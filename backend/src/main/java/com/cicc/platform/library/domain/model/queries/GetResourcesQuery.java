package com.cicc.platform.library.domain.model.queries;

/**
 * Resources of the library, filtered.
 *
 * @param text words to find in title, description or area; ignored when empty
 * @param area one area label, or empty for all
 * @param kind one kind, or empty for all
 * @param includeUnpublished whether unpublished resources are included (only for editors)
 */
public record GetResourcesQuery(String text, String area, String kind, boolean includeUnpublished) {
}
