package com.cicc.platform.overview.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Vista general: the same figures as the Django dashboard, for the signed-in person.
 */
@Schema(name = "DashboardResponse", description = "Overview for the signed-in person")
public record DashboardResource(
    @Schema(description = "Every resource, published or not", example = "18")
    long resourceCount,

    @Schema(description = "Lessons completed by the person", example = "4")
    long progressCount,

    @Schema(description = "Assessments", example = "2")
    long assessmentCount,

    @Schema(description = "Lessons of every path", example = "23")
    long lessonCount,

    @Schema(description = "Areas with published resources", example = "3")
    long areaCount,

    @Schema(description = "Names of those areas, in order", example = "[\"Mainframe\", \"Distribuido\", \"Transversal\"]")
    List<String> areaNames,

    @Schema(description = "Next challenge: the first assessment the person has not passed, or the first one; null without assessments")
    RecommendedAssessment recommended,

    @Schema(description = "Learning paths with their number of lessons")
    List<PathCard> paths,

    @Schema(description = "Published resources")
    List<ResourceCard> resources
) {
    public record RecommendedAssessment(Long id, String title, String area, long questionCount) {
    }

    public record PathCard(Long id, String slug, String title, String area, String description, long lessonCount) {
    }

    public record ResourceCard(Long id, String displayTitle, String area, String displayKind, String learningPathSlug) {
    }
}
