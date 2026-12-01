package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Request to create a lesson
 */
@Schema(
    name = "CreateLessonRequest",
    description = "Request to create a lesson",
    example = "{\"title\": \"Semana 1\", \"bodyHtml\": \"<h2>Objetivo</h2>\", \"position\": 1}"
)
public record CreateLessonResource(
    @Schema(description = "Title", example = "Semana 1")
    String title,

    @Schema(description = "Content in HTML; it is sanitized", example = "<h2>Objetivo</h2>")
    String bodyHtml,

    @Schema(description = "Plain text, used only when there is no HTML", example = "")
    String body,

    @Schema(description = "Position in the path, unique in it", example = "1")
    Integer position
) {
}
