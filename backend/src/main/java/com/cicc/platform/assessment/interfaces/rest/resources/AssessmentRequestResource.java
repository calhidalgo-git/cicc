package com.cicc.platform.assessment.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "AssessmentRequest", description = "Data of an assessment",
        example = "{\"title\": \"Fundamentos QA Mainframe\", \"area\": \"Mainframe\", \"minutes\": 20, \"passScore\": 70, \"maxAttempts\": 0}")
public record AssessmentRequestResource(
    @Schema(description = "Title", example = "Fundamentos QA Mainframe")
    String title,

    @Schema(description = "Area", example = "Mainframe")
    String area,

    @Schema(description = "Duration in minutes, 1 to 240; 20 when empty", example = "20")
    Integer minutes,

    @Schema(description = "Percentage to pass, 0 to 100; 70 when empty", example = "70")
    Integer passScore,

    @Schema(description = "Finished attempts allowed per person; 0 or empty means no limit", example = "0")
    Integer maxAttempts
) {
}
