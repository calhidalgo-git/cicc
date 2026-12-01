package com.cicc.platform.assessment.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(name = "SavedAnswersResponse", description = "The answers were saved", example = "{\"saved\": true, \"at\": \"2026-11-30T15:04:05Z\"}")
public record SavedAnswersResource(
    @Schema(description = "Always true", example = "true")
    boolean saved,

    @Schema(description = "When they were saved")
    Instant at
) {
}
