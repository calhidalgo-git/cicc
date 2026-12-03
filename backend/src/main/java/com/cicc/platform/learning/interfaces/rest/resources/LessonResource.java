package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Lesson as stored, returned after creating or editing it
 */
@Schema(
    name = "LessonResponse",
    description = "Lesson as stored, returned after creating or editing it",
    example = "{\"id\": 7, \"learningPathId\": 1, \"title\": \"Semana 1\", \"position\": 1, \"official\": false}"
)
public record LessonResource(
    @Schema(description = "Identifier", example = "7")
    Long id,

    @Schema(description = "Identifier of the path", example = "1")
    Long learningPathId,

    @Schema(description = "Title", example = "Semana 1")
    String title,

    @Schema(description = "Content in safe HTML", example = "<h2>Objetivo</h2>")
    String bodyHtml,

    @Schema(description = "Plain text used by the search", example = "Objetivo")
    String body,

    @Schema(description = "Position in the path", example = "1")
    int position,

    @Schema(description = "Whether it is an official lesson of a course", example = "false")
    boolean official
) {
}
