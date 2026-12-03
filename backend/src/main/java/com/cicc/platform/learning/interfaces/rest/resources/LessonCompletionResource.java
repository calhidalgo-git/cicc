package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The lesson is completed for the signed-in user
 */
@Schema(
    name = "LessonCompletionResponse",
    description = "The lesson is completed for the signed-in user",
    example = "{\"lessonId\": 7, \"completed\": true}"
)
public record LessonCompletionResource(
    @Schema(description = "Identifier of the lesson", example = "7")
    Long lessonId,

    @Schema(description = "Always true", example = "true")
    boolean completed
) {
}
