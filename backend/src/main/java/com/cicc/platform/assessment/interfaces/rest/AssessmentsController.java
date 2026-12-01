package com.cicc.platform.assessment.interfaces.rest;

import com.cicc.platform.assessment.application.commandservices.AssessmentCommandService;
import com.cicc.platform.assessment.application.commandservices.AttemptCommandService;
import com.cicc.platform.assessment.application.queryservices.AssessmentQueryService;
import com.cicc.platform.assessment.application.queryservices.AttemptQueryService;
import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.aggregates.Attempt;
import com.cicc.platform.assessment.domain.model.commands.CreateAssessmentCommand;
import com.cicc.platform.assessment.domain.model.commands.CreateQuestionCommand;
import com.cicc.platform.assessment.domain.model.commands.StartAttemptCommand;
import com.cicc.platform.assessment.domain.model.commands.UpdateAssessmentCommand;
import com.cicc.platform.assessment.domain.model.queries.GetAllAssessmentsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAssessmentByIdQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAttemptsByUserIdQuery;
import com.cicc.platform.assessment.domain.model.queries.GetQuestionsByAssessmentIdQuery;
import com.cicc.platform.assessment.interfaces.rest.resources.AssessmentRequestResource;
import com.cicc.platform.assessment.interfaces.rest.resources.AssessmentResource;
import com.cicc.platform.assessment.interfaces.rest.resources.AttemptResource;
import com.cicc.platform.assessment.interfaces.rest.resources.QuestionRequestResource;
import com.cicc.platform.assessment.interfaces.rest.resources.QuestionResource;
import com.cicc.platform.assessment.interfaces.rest.transform.AttemptResourceFromEntityAssembler;
import com.cicc.platform.audit.interfaces.acl.AuditContextFacade;
import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import com.cicc.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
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

import java.time.Instant;
import java.util.List;

/**
 * Assessments controller: catalog, editing, the bank of each assessment and starting an attempt.
 */
@RestController
@RequestMapping(value = "/api/v1/assessments", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Assessments", description = "Timed exams with their question bank")
public class AssessmentsController {
    private final AssessmentQueryService assessmentQueryService;
    private final AssessmentCommandService assessmentCommandService;
    private final AttemptQueryService attemptQueryService;
    private final AttemptCommandService attemptCommandService;
    private final IamContextFacade iamContextFacade;
    private final AuditContextFacade auditContextFacade;

    public AssessmentsController(AssessmentQueryService assessmentQueryService, AssessmentCommandService assessmentCommandService,
                                 AttemptQueryService attemptQueryService, AttemptCommandService attemptCommandService,
                                 IamContextFacade iamContextFacade, AuditContextFacade auditContextFacade) {
        this.assessmentQueryService = assessmentQueryService;
        this.assessmentCommandService = assessmentCommandService;
        this.attemptQueryService = attemptQueryService;
        this.attemptCommandService = attemptCommandService;
        this.iamContextFacade = iamContextFacade;
        this.auditContextFacade = auditContextFacade;
    }

    @GetMapping
    @Operation(summary = "Get all assessments", description = "Catalog with the questions, the attempts used and left, and the open attempt of the signed-in user.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = @ApiResponse(responseCode = "200", description = "Assessments retrieved",
            content = @Content(schema = @Schema(implementation = AssessmentResource.class))))
    public ResponseEntity<List<AssessmentResource>> getAllAssessments(
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var counts = assessmentQueryService.countQuestionsByAssessment();
        var attempts = attemptQueryService.handle(new GetAttemptsByUserIdQuery(userId(authentication)));
        var resources = assessmentQueryService.handle(new GetAllAssessmentsQuery()).stream()
                .map(assessment -> toResource(assessment, counts.getOrDefault(assessment.getId(), 0L), attempts))
                .toList();
        return ResponseEntity.ok(resources);
    }

    @GetMapping("/{assessmentId}")
    @Operation(summary = "Get an assessment", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Assessment retrieved",
                    content = @Content(schema = @Schema(implementation = AssessmentResource.class))),
            @ApiResponse(responseCode = "404", description = "Assessment not found")
    })
    public ResponseEntity<?> getAssessmentById(
            @PathVariable @Parameter(description = "Identifier", example = "1") Long assessmentId,
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var assessment = assessmentQueryService.handle(new GetAssessmentByIdQuery(assessmentId));
        if (assessment.isEmpty()) {
            return error(ApplicationError.notFound("Assessment", assessmentId.toString()));
        }
        var count = assessmentQueryService.countQuestionsByAssessment().getOrDefault(assessmentId, 0L);
        var attempts = attemptQueryService.handle(new GetAttemptsByUserIdQuery(userId(authentication)));
        return ResponseEntity.ok(toResource(assessment.get(), count, attempts));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('add_assessment')")
    @Operation(summary = "Create assessment", description = "Requires add_assessment.", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Assessment created"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - add_assessment permission required")
    })
    public ResponseEntity<?> createAssessment(@RequestBody AssessmentRequestResource resource, Authentication authentication,
                                              @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var command = new CreateAssessmentCommand(resource.title(), resource.area(), orDefault(resource.minutes(), 20),
                orDefault(resource.passScore(), 70), orDefault(resource.maxAttempts(), 0));
        var result = assessmentCommandService.handle(command);
        return ResponseEntityAssembler.toResponseEntityFromResult(result, created -> toResource(created, 0, List.of()), HttpStatus.CREATED);
    }

    @PutMapping(value = "/{assessmentId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('change_assessment')")
    @Operation(summary = "Update assessment", description = "Requires change_assessment. Open and finished attempts keep their deadline and their copy of the questions.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Assessment updated"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - change_assessment permission required"),
            @ApiResponse(responseCode = "404", description = "Assessment not found")
    })
    public ResponseEntity<?> updateAssessment(@PathVariable Long assessmentId, @RequestBody AssessmentRequestResource resource,
                                              Authentication authentication,
                                              @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var command = new UpdateAssessmentCommand(assessmentId, resource.title(), resource.area(), orDefault(resource.minutes(), 20),
                orDefault(resource.passScore(), 70), orDefault(resource.maxAttempts(), 0));
        var result = assessmentCommandService.handle(command);
        var count = assessmentQueryService.countQuestionsByAssessment().getOrDefault(assessmentId, 0L);
        return ResponseEntityAssembler.toResponseEntityFromResult(result, updated -> toResource(updated, count, List.of()), HttpStatus.OK);
    }

    @GetMapping("/{assessmentId}/questions")
    @PreAuthorize("hasAuthority('view_question')")
    @Operation(summary = "Get the questions of an assessment", description = "With the correct answers. Requires view_question.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Questions retrieved",
                    content = @Content(schema = @Schema(implementation = QuestionResource.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden - view_question permission required"),
            @ApiResponse(responseCode = "404", description = "Assessment not found")
    })
    public ResponseEntity<?> getQuestions(@PathVariable Long assessmentId,
                                          @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var assessment = assessmentQueryService.handle(new GetAssessmentByIdQuery(assessmentId));
        if (assessment.isEmpty()) {
            return error(ApplicationError.notFound("Assessment", assessmentId.toString()));
        }
        var questions = assessmentQueryService.handle(new GetQuestionsByAssessmentIdQuery(assessmentId)).stream()
                .map(question -> new QuestionResource(question.getId(), question.getAssessmentId(), assessment.get().getTitle(),
                        question.getText(), question.getOptions(), question.getCorrect(), question.getExplanation()))
                .toList();
        return ResponseEntity.ok(questions);
    }

    @PostMapping(value = "/{assessmentId}/questions", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('add_question')")
    @Operation(summary = "Add a question", description = "Requires add_question.", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Question created",
                    content = @Content(schema = @Schema(implementation = QuestionResource.class))),
            @ApiResponse(responseCode = "400", description = "Fewer than two options or the correct index is out of range"),
            @ApiResponse(responseCode = "403", description = "Forbidden - add_question permission required"),
            @ApiResponse(responseCode = "404", description = "Assessment not found")
    })
    public ResponseEntity<?> createQuestion(@PathVariable Long assessmentId, @RequestBody QuestionRequestResource resource,
                                            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var command = new CreateQuestionCommand(assessmentId, resource.text(), resource.options(), resource.correct(), resource.explanation());
        var result = assessmentCommandService.handle(command);
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                question -> new QuestionResource(question.getId(), question.getAssessmentId(), titleOf(question.getAssessmentId()),
                        question.getText(), question.getOptions(), question.getCorrect(), question.getExplanation()),
                HttpStatus.CREATED);
    }

    @PostMapping("/{assessmentId}/attempts")
    @Operation(summary = "Start an attempt",
            description = "Takes a copy of the questions and starts the timer. With an open attempt it returns that one (200) instead of a new one (201). "
                    + "Without questions gives 400 and without attempts left gives 403.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Attempt started",
                    content = @Content(schema = @Schema(implementation = AttemptResource.class))),
            @ApiResponse(responseCode = "200", description = "The open attempt, to resume"),
            @ApiResponse(responseCode = "400", description = "The assessment has no questions"),
            @ApiResponse(responseCode = "403", description = "No attempts left"),
            @ApiResponse(responseCode = "404", description = "Assessment not found")
    })
    public ResponseEntity<?> startAttempt(@PathVariable Long assessmentId, Authentication authentication,
                                          @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = attemptCommandService.handle(new StartAttemptCommand(userId(authentication), assessmentId, Instant.now()));
        if (result instanceof Result.Success<AttemptCommandService.StartedAttempt, ApplicationError>(var started)) {
            var assessment = assessmentQueryService.handle(new GetAssessmentByIdQuery(assessmentId)).orElseThrow();
            if (started.created()) {
                auditContextFacade.record(authentication.getName(), "Inicio evaluación %d".formatted(assessmentId));
            }
            return ResponseEntity.status(started.created() ? HttpStatus.CREATED : HttpStatus.OK)
                    .body(AttemptResourceFromEntityAssembler.toResourceFromEntity(started.attempt(), assessment));
        }
        return error(((Result.Failure<AttemptCommandService.StartedAttempt, ApplicationError>) result).error());
    }

    private AssessmentResource toResource(Assessment assessment, long questionCount, List<Attempt> attemptsOfUser) {
        var mine = attemptsOfUser.stream().filter(attempt -> attempt.getAssessmentId().equals(assessment.getId())).toList();
        long used = mine.stream().filter(Attempt::isFinished).count();
        var open = mine.stream().filter(attempt -> !attempt.isFinished()).map(Attempt::getId).findFirst().orElse(null);
        var passed = mine.stream().anyMatch(attempt -> attempt.isFinished() && assessment.isPassedWith(attempt.getScore()));
        Long left = assessment.hasAttemptLimit() ? Math.max(0, assessment.getMaxAttempts() - used) : null;
        var canStart = questionCount > 0 && (open != null || assessment.allowsAnotherAttempt(used));
        return new AssessmentResource(assessment.getId(), assessment.getTitle(), assessment.getArea(), assessment.getMinutes(),
                assessment.getPassScore(), assessment.getMaxAttempts(), questionCount, used, left, open, passed, canStart);
    }

    private String titleOf(Long assessmentId) {
        return assessmentQueryService.handle(new GetAssessmentByIdQuery(assessmentId)).map(Assessment::getTitle).orElse("");
    }

    private Long userId(Authentication authentication) {
        return iamContextFacade.fetchUserIdByUsername(authentication.getName());
    }

    private static int orDefault(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private static ResponseEntity<?> error(ApplicationError error) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(error);
    }
}
