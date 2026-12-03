package com.cicc.platform.assessment.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Schema(name = "AttemptResponse",
        description = "An attempt. While it is open it has the questions without answers; once finished it has the score and the results.")
public record AttemptResource(
    @Schema(description = "Identifier", example = "9")
    Long id,

    @Schema(description = "Assessment", example = "1")
    Long assessmentId,

    @Schema(description = "Title of the assessment", example = "Fundamentos QA Mainframe")
    String assessmentTitle,

    @Schema(description = "When it started")
    Instant startedAt,

    @Schema(description = "When it closes; the timer counts down to this")
    Instant deadline,

    @Schema(description = "Whether it is finished", example = "false")
    boolean finished,

    @Schema(description = "Score in percent, once finished", example = "66.7")
    Double score,

    @Schema(description = "Whether it passed, once finished", example = "false")
    Boolean passed,

    @Schema(description = "Questions of the copy taken at the start, while open")
    List<ExamQuestionResource> questions,

    @Schema(description = "Saved answers: question id to option index")
    Map<String, Integer> answers,

    @Schema(description = "Results per question, once finished")
    List<AttemptResultRowResource> results
) {
}
