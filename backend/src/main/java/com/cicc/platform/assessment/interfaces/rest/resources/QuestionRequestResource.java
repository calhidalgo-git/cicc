package com.cicc.platform.assessment.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "QuestionRequest", description = "Question of the bank",
        example = "{\"text\": \"¿Qué valida un smoke test?\", \"options\": [\"Flujo crítico\", \"Color del logo\"], \"correct\": 0, \"explanation\": \"Verifica viabilidad básica.\"}")
public record QuestionRequestResource(
    @Schema(description = "Statement", example = "¿Qué valida un smoke test?")
    String text,

    @Schema(description = "At least two options")
    List<String> options,

    @Schema(description = "Index of the correct option, starting at 0", example = "0")
    Integer correct,

    @Schema(description = "Explanation shown in the results", example = "Verifica viabilidad básica.")
    String explanation
) {
}
