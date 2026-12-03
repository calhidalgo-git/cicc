package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Request to place a path in a topic of the library.
 */
@Schema(
    name = "LearningPathTopicRequest",
    description = "Topic of the library, or null to take the path out",
    example = "{\"topic\": \"mainframe\"}"
)
public record LearningPathTopicResource(
    @Schema(description = "Slug of a section that hangs from the library", example = "mainframe", nullable = true)
    String topic
) {
}
