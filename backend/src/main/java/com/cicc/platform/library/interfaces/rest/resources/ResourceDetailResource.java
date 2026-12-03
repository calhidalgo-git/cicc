package com.cicc.platform.library.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Resource page: the card and its versions.
 */
@Schema(name = "ResourceDetailResponse", description = "Resource with its versions")
public record ResourceDetailResource(
    @Schema(description = "The resource card")
    ResourceResource resource,

    @Schema(description = "Versions ordered by number")
    List<ResourceVersionResource> versions
) {
}
