package com.cicc.platform.overview.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Results of the global search, grouped like the Django page: resources, lessons, learning paths,
 * theory of the menu sections the person can open, and assessments.
 */
@Schema(name = "SearchResultsResponse", description = "Results of the global search")
public record SearchResultsResource(
    @Schema(description = "What was searched", example = "batch")
    String query,

    @Schema(description = "Published resources")
    List<ResourceMatch> resources,

    @Schema(description = "Lessons")
    List<LessonMatch> lessons,

    @Schema(description = "Learning paths")
    List<PathMatch> paths,

    @Schema(description = "Theory of the sections the person can open")
    List<TheoryMatch> theory,

    @Schema(description = "Assessments")
    List<AssessmentMatch> assessments
) {
    public record ResourceMatch(Long id, String title, String displayTitle, String area, String displayKind, String learningPathSlug) {
    }

    public record LessonMatch(Long id, String title, int position, String learningPathSlug, String learningPathTitle) {
    }

    public record PathMatch(Long id, String slug, String title) {
    }

    public record TheoryMatch(String slug, String title) {
    }

    public record AssessmentMatch(Long id, String title, String area, long questionCount) {
    }
}
