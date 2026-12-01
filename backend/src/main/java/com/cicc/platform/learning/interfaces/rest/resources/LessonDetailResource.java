package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Lesson to read, with navigation inside its path
 */
@Schema(
    name = "LessonDetailResponse",
    description = "Lesson to read, with navigation inside its path",
    example = "{\"id\": 7, \"learningPathSlug\": \"fundamentos-qa\", \"position\": 1, \"number\": 1, \"total\": 6, \"title\": \"Semana 1\", \"nextPosition\": 2}"
)
public record LessonDetailResource(
    @Schema(description = "Identifier", example = "7")
    Long id,

    @Schema(description = "Address of the path", example = "fundamentos-qa")
    String learningPathSlug,

    @Schema(description = "Title of the path", example = "Fundamentos QA")
    String learningPathTitle,

    @Schema(description = "Position in the path", example = "1")
    int position,

    @Schema(description = "Ordinal number in the path, starting at 1", example = "1")
    int number,

    @Schema(description = "Number of lessons in the path", example = "6")
    int total,

    @Schema(description = "Title", example = "Semana 1")
    String title,

    @Schema(description = "Content in safe HTML", example = "<h2>Objetivo</h2>")
    String bodyHtml,

    @Schema(description = "Plain text, shown when there is no HTML", example = "")
    String body,

    @Schema(description = "Whether the signed-in user completed it", example = "false")
    boolean completed,

    @Schema(description = "Position of the previous lesson, or null", example = "")
    Integer previousPosition,

    @Schema(description = "Position of the next lesson, or null", example = "2")
    Integer nextPosition
) {
}
