package com.cicc.platform.content.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "SectionResponse", description = "Entry of the menu the signed-in user can open",
        example = "{\"slug\": \"library\", \"label\": \"Biblioteca\", \"icon\": \"▤\"}")
public record SectionResource(
    @Schema(description = "Stable key", example = "library")
    String slug,

    @Schema(description = "Name in the menu", example = "Biblioteca")
    String label,

    @Schema(description = "Symbol", example = "▤")
    String icon
) {
}
