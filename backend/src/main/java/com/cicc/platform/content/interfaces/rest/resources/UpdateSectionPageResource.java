package com.cicc.platform.content.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "UpdateSectionPageRequest", description = "Theory of a section written by an editor",
        example = "{\"title\": \"Biblioteca\", \"introHtml\": \"<p>Guías</p>\", \"blocks\": [{\"title\": \"Cómo buscar\", \"bodyHtml\": \"<p>Usa el buscador</p>\"}]}")
public record UpdateSectionPageResource(
    @Schema(description = "Title", example = "Biblioteca")
    String title,

    @Schema(description = "Introduction in HTML; it is sanitized", example = "<p>Guías</p>")
    String introHtml,

    @Schema(description = "Blocks in order; they replace the current ones")
    List<SectionBlockResource> blocks
) {
}
