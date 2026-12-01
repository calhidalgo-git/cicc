package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Lesson in the index of a learning path
 */
@Schema(
    name = "LessonSummaryResponse",
    description = "Lesson in the index of a learning path",
    example = "{\"id\": 7, \"position\": 1, \"title\": \"Semana 1\", \"completed\": true}"
)
public record LessonSummaryResource(
    @Schema(description = "Identifier", example = "7")
    Long id,

    @Schema(description = "Position in the path", example = "1")
    int position,

    @Schema(description = "Title", example = "Semana 1")
    String title,

    @Schema(description = "Whether the signed-in user completed it", example = "true")
    boolean completed
) {
}
