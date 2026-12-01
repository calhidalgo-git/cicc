package com.cicc.platform.assessment.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "QuestionResponse", description = "Question of the bank, with the correct answer. Only for view_question.")
public record QuestionResource(
    @Schema(description = "Identifier", example = "4")
    Long id,

    @Schema(description = "Assessment", example = "1")
    Long assessmentId,

    @Schema(description = "Title of the assessment", example = "Fundamentos QA Mainframe")
    String assessmentTitle,

    @Schema(description = "Statement")
    String text,

    @Schema(description = "Options")
    List<String> options,

    @Schema(description = "Index of the correct option", example = "0")
    int correct,

    @Schema(description = "Explanation")
    String explanation
) {
}
