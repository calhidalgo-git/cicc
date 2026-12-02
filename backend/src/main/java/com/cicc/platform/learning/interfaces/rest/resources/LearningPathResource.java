package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Learning path in the catalog with the progress of the signed-in user
 */
@Schema(
    name = "LearningPathResponse",
    description = "Learning path in the catalog with the progress of the signed-in user",
    example = "{\"id\": 1, \"slug\": \"fundamentos-qa\", \"title\": \"Fundamentos QA\", \"lessonCount\": 6, \"completedCount\": 2, \"percent\": 33}"
)
public record LearningPathResource(
    @Schema(description = "Identifier", example = "1")
    Long id,

    @Schema(description = "Address", example = "fundamentos-qa")
    String slug,

    @Schema(description = "Title", example = "Fundamentos QA")
    String title,

    @Schema(description = "Area", example = "Transversal")
    String area,

    @Schema(description = "Description", example = "Una ruta progresiva")
    String description,

    @Schema(description = "Order in listings", example = "1")
    int position,

    @Schema(description = "Whether it is an official course", example = "true")
    boolean official,

    @Schema(description = "Topic of the library it belongs to, or null", example = "mainframe", nullable = true)
    String topic,

    @Schema(description = "Number of lessons", example = "6")
    int lessonCount,

    @Schema(description = "Lessons completed by the signed-in user", example = "2")
    int completedCount,

    @Schema(description = "Percentage completed", example = "33")
    int percent
) {
}
