package com.cicc.platform.assessment.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "AssessmentResponse", description = "Assessment in the catalog with the attempts of the signed-in user")
public record AssessmentResource(
    @Schema(description = "Identifier", example = "1")
    Long id,

    @Schema(description = "Title", example = "Fundamentos QA Mainframe")
    String title,

    @Schema(description = "Area", example = "Mainframe")
    String area,

    @Schema(description = "Duration in minutes", example = "20")
    int minutes,

    @Schema(description = "Percentage to pass", example = "70")
    int passScore,

    @Schema(description = "Finished attempts allowed; 0 means no limit", example = "3")
    int maxAttempts,

    @Schema(description = "Number of questions", example = "10")
    long questionCount,

    @Schema(description = "Finished attempts of the signed-in user", example = "1")
    long attemptsUsed,

    @Schema(description = "Attempts left, or null without limit", example = "2")
    Long attemptsLeft,

    @Schema(description = "Open attempt to resume, or null", example = "")
    Long openAttemptId,

    @Schema(description = "Whether the user passed it in a finished attempt", example = "false")
    boolean passed,

    @Schema(description = "Whether the user can start or resume it", example = "true")
    boolean canStart
) {
}
