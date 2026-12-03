package com.cicc.platform.assessment.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "AttemptResultRowResponse", description = "Result of one question of a finished attempt")
public record AttemptResultRowResource(
    @Schema(description = "Identifier of the question", example = "4")
    Long questionId,

    @Schema(description = "Statement")
    String text,

    @Schema(description = "Options")
    List<String> options,

    @Schema(description = "Chosen option, or null when unanswered", example = "1")
    Integer chosen,

    @Schema(description = "Index of the correct option", example = "0")
    int correct,

    @Schema(description = "Text of the correct option", example = "Flujo crítico")
    String correctOption,

    @Schema(description = "Explanation")
    String explanation,

    @Schema(description = "Whether the chosen option was right", example = "false")
    boolean right
) {
}
