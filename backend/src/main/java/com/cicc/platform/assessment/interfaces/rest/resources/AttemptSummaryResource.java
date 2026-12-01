package com.cicc.platform.assessment.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "AttemptSummaryResponse", description = "Finished attempt in the results history")
public record AttemptSummaryResource(
    @Schema(description = "Identifier", example = "9")
    Long id,

    @Schema(description = "Assessment", example = "1")
    Long assessmentId,

    @Schema(description = "Title of the assessment", example = "Fundamentos QA Mainframe")
    String assessmentTitle,

    @Schema(description = "Area", example = "Mainframe")
    String area,

    @Schema(description = "Score in percent", example = "80.0")
    double score,

    @Schema(description = "Whether it passed", example = "true")
    boolean passed,

    @Schema(description = "When it started")
    Instant startedAt
) {
}
