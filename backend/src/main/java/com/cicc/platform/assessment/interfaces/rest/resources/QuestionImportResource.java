package com.cicc.platform.assessment.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "QuestionImportResponse", description = "Questions imported", example = "{\"imported\": 12}")
public record QuestionImportResource(
    @Schema(description = "How many questions were created", example = "12")
    int imported
) {
}
