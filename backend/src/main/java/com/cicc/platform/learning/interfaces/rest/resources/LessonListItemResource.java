package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Lesson in the list of every lesson
 */
@Schema(
    name = "LessonListItemResponse",
    description = "Lesson in the list of every lesson",
    example = "{\"id\": 7, \"learningPathSlug\": \"fundamentos-qa\", \"learningPathTitle\": \"Fundamentos QA\", \"position\": 1, \"title\": \"Semana 1\", \"completed\": true}"
)
public record LessonListItemResource(
    @Schema(description = "Identifier", example = "7")
    Long id,

    @Schema(description = "Address of the path", example = "fundamentos-qa")
    String learningPathSlug,

    @Schema(description = "Title of the path", example = "Fundamentos QA")
    String learningPathTitle,

    @Schema(description = "Position in the path", example = "1")
    int position,

    @Schema(description = "Title", example = "Semana 1")
    String title,

    @Schema(description = "Whether the signed-in user completed it", example = "true")
    boolean completed
) {
}
