package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * Cover of a learning path: introduction, lessons and progress
 */
@Schema(
    name = "LearningPathDetailResponse",
    description = "Cover of a learning path: introduction, lessons and progress",
    example = "{\"id\": 1, \"slug\": \"fundamentos-qa\", \"title\": \"Fundamentos QA\", \"completedCount\": 2, \"percent\": 33}"
)
public record LearningPathDetailResource(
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

    @Schema(description = "Introduction in safe HTML", example = "<p>Bienvenida</p>")
    String introHtml,

    @Schema(description = "Whether it is an official course", example = "true")
    boolean official,

    @Schema(description = "Topic of the library it belongs to, or null", example = "mainframe", nullable = true)
    String topic,

    @Schema(description = "Lessons ordered by position", example = "[]")
    List<LessonSummaryResource> lessons,

    @Schema(description = "Lessons completed by the signed-in user", example = "2")
    int completedCount,

    @Schema(description = "Percentage completed", example = "33")
    int percent
) {
}
