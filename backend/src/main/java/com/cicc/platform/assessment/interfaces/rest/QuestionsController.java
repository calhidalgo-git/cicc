package com.cicc.platform.assessment.interfaces.rest;

import com.cicc.platform.assessment.application.commandservices.AssessmentCommandService;
import com.cicc.platform.assessment.application.queryservices.AssessmentQueryService;
import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.commands.UpdateQuestionCommand;
import com.cicc.platform.assessment.domain.model.queries.GetAllAssessmentsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAllQuestionsQuery;
import com.cicc.platform.assessment.interfaces.rest.resources.QuestionRequestResource;
import com.cicc.platform.assessment.interfaces.rest.resources.QuestionResource;
import com.cicc.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Bank of questions of every assessment.
 */
@RestController
@RequestMapping(value = "/api/v1/questions", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Questions", description = "The question bank, with the correct answers")
public class QuestionsController {
    private final AssessmentQueryService assessmentQueryService;
    private final AssessmentCommandService assessmentCommandService;

    public QuestionsController(AssessmentQueryService assessmentQueryService, AssessmentCommandService assessmentCommandService) {
        this.assessmentQueryService = assessmentQueryService;
        this.assessmentCommandService = assessmentCommandService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('view_question')")
    @Operation(summary = "Get the question bank", description = "Every question with its assessment. Requires view_question.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Questions retrieved",
                    content = @Content(schema = @Schema(implementation = QuestionResource.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden - view_question permission required")
    })
    public ResponseEntity<List<QuestionResource>> getAllQuestions(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        Map<Long, Assessment> assessments = assessmentQueryService.handle(new GetAllAssessmentsQuery()).stream()
                .collect(Collectors.toMap(Assessment::getId, Function.identity()));
        var resources = assessmentQueryService.handle(new GetAllQuestionsQuery()).stream()
                .map(question -> new QuestionResource(question.getId(), question.getAssessmentId(),
                        assessments.containsKey(question.getAssessmentId()) ? assessments.get(question.getAssessmentId()).getTitle() : "",
                        question.getText(), question.getOptions(), question.getCorrect(), question.getExplanation()))
                .toList();
        return ResponseEntity.ok(resources);
    }

    @PutMapping(value = "/{questionId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('change_question')")
    @Operation(summary = "Update a question", description = "Attempts already started keep their copy (D8). Requires change_question.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Question updated",
                    content = @Content(schema = @Schema(implementation = QuestionResource.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - change_question permission required"),
            @ApiResponse(responseCode = "404", description = "Question not found")
    })
    public ResponseEntity<?> updateQuestion(@PathVariable @Parameter(description = "Identifier", example = "4") Long questionId,
                                            @RequestBody QuestionRequestResource resource,
                                            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var command = new UpdateQuestionCommand(questionId, resource.text(), resource.options(), resource.correct(), resource.explanation());
        var result = assessmentCommandService.handle(command);
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                question -> new QuestionResource(question.getId(), question.getAssessmentId(), "", question.getText(),
                        question.getOptions(), question.getCorrect(), question.getExplanation()),
                HttpStatus.OK);
    }
}
