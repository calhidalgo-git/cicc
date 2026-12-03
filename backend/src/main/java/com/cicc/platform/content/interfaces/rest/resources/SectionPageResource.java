package com.cicc.platform.content.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Date;
import java.util.List;

@Schema(name = "SectionPageResponse", description = "Theory shown at the top of a section")
public record SectionPageResource(
    @Schema(description = "Section", example = "library")
    String slug,

    @Schema(description = "Title", example = "Biblioteca")
    String title,

    @Schema(description = "Introduction in safe HTML", example = "<p>Guías y manuales</p>")
    String introHtml,

    @Schema(description = "Blocks in order")
    List<SectionBlockResource> blocks,

    @Schema(description = "Whether there is no theory yet", example = "false")
    boolean empty,

    @Schema(description = "EMPTY, FILE or ADMIN", example = "ADMIN")
    String origin,

    @Schema(description = "When it changed")
    Date updatedAt
) {
}
