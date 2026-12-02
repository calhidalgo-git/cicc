package com.cicc.platform.overview.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * A topic of the knowledge of the area with its courses and the progress of the signed-in user.
 */
@Schema(name = "KnowledgeTopicResponse", description = "Topic of the library with its courses and progress")
public record KnowledgeTopicResource(
    @Schema(description = "Slug of the section", example = "mainframe")
    String slug,

    @Schema(description = "Name in the menu", example = "Mainframe")
    String label,

    @Schema(description = "Learning paths of the topic, in catalog order")
    List<Course> courses,

    @Schema(description = "Lessons of all its courses", example = "67")
    int lessonCount,

    @Schema(description = "Lessons completed by the signed-in user", example = "12")
    int completedCount,

    @Schema(description = "Percentage completed", example = "18")
    int percent
) {
    /**
     * A course of the topic.
     */
    @Schema(name = "KnowledgeTopicCourse")
    public record Course(Long id, String slug, String title, String area, int lessonCount, int completedCount, int percent) {
    }
}
