package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Request to move a lesson to another path.
 */
@Schema(
    name = "MoveLessonRequest",
    description = "Path the lesson goes to and its position there",
    example = "{\"learningPathId\": 4, \"position\": 3}"
)
public record MoveLessonResource(
    @Schema(description = "Id of the destination path", example = "4")
    Long learningPathId,

    @Schema(description = "Position in the destination path, unique in it", example = "3")
    Integer position
) {
}
