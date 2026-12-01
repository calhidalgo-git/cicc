package com.cicc.platform.assessment.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "ExamQuestionResponse", description = "Question of an open attempt: no correct answer and no explanation")
public record ExamQuestionResource(
    @Schema(description = "Identifier; the answers use it as key", example = "4")
    Long id,

    @Schema(description = "Statement")
    String text,

    @Schema(description = "Options")
    List<String> options
) {
}
