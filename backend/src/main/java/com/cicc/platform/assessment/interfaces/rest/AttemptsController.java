package com.cicc.platform.assessment.interfaces.rest;

import com.cicc.platform.assessment.application.commandservices.AttemptCommandService;
import com.cicc.platform.assessment.application.queryservices.AssessmentQueryService;
import com.cicc.platform.assessment.application.queryservices.AttemptQueryService;
import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.aggregates.Attempt;
import com.cicc.platform.assessment.domain.model.commands.CloseExpiredAttemptsCommand;
import com.cicc.platform.assessment.domain.model.commands.FinishAttemptCommand;
import com.cicc.platform.assessment.domain.model.commands.SaveAnswersCommand;
import com.cicc.platform.assessment.domain.model.queries.GetAllAssessmentsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAssessmentByIdQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAttemptByIdQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAttemptsByUserIdQuery;
import com.cicc.platform.assessment.interfaces.rest.resources.AttemptResource;
import com.cicc.platform.assessment.interfaces.rest.resources.AttemptSummaryResource;
import com.cicc.platform.assessment.interfaces.rest.resources.SavedAnswersResource;
import com.cicc.platform.assessment.interfaces.rest.transform.AttemptResourceFromEntityAssembler;
import com.cicc.platform.audit.interfaces.acl.AuditContextFacade;
import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import com.cicc.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Attempts of the signed-in user: the exam, saving answers, submitting and the results.
 * Each person only reaches their own attempts; any other id gives 404.
 */
@RestController
@RequestMapping(value = "/api/v1/attempts", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Attempts", description = "Taking an assessment and its results")
public class AttemptsController {
    private final AttemptQueryService attemptQueryService;
    private final AttemptCommandService attemptCommandService;
    private final AssessmentQueryService assessmentQueryService;
    private final IamContextFacade iamContextFacade;
    private final AuditContextFacade auditContextFacade;

    public AttemptsController(AttemptQueryService attemptQueryService, AttemptCommandService attemptCommandService,
                              AssessmentQueryService assessmentQueryService, IamContextFacade iamContextFacade,
                              AuditContextFacade auditContextFacade) {
        this.attemptQueryService = attemptQueryService;
        this.attemptCommandService = attemptCommandService;
        this.assessmentQueryService = assessmentQueryService;
        this.iamContextFacade = iamContextFacade;
        this.auditContextFacade = auditContextFacade;
    }

    @GetMapping
    @Operation(summary = "Get my results", description = "Finished attempts of the signed-in user (Mis resultados).",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = @ApiResponse(responseCode = "200", description = "Results retrieved",
            content = @Content(schema = @Schema(implementation = AttemptSummaryResource.class))))
    public ResponseEntity<List<AttemptSummaryResource>> getMyResults(
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        Map<Long, Assessment> assessments = assessmentQueryService.handle(new GetAllAssessmentsQuery()).stream()
                .collect(Collectors.toMap(Assessment::getId, Function.identity()));
        var resources = attemptQueryService.handle(new GetAttemptsByUserIdQuery(userId(authentication))).stream()
                .filter(Attempt::isFinished)
                .filter(attempt -> assessments.containsKey(attempt.getAssessmentId()))
                .map(attempt -> AttemptResourceFromEntityAssembler.toSummaryFromEntity(attempt, assessments.get(attempt.getAssessmentId())))
                .toList();
        return ResponseEntity.ok(resources);
    }

    @GetMapping("/{attemptId}")
    @Operation(summary = "Get an attempt",
            description = "While open: the questions without answers and the deadline. Finished: score and results. An expired attempt is graded first.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Attempt retrieved",
                    content = @Content(schema = @Schema(implementation = AttemptResource.class))),
            @ApiResponse(responseCode = "404", description = "Attempt not found or not yours")
    })
    public ResponseEntity<?> getAttempt(@PathVariable @Parameter(description = "Identifier", example = "9") Long attemptId,
                                        Authentication authentication,
                                        @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var userId = userId(authentication);
        var attempt = attemptQueryService.handle(new GetAttemptByIdQuery(attemptId)).filter(found -> found.isOwnedBy(userId));
        if (attempt.isEmpty()) {
            return error(ApplicationError.notFound("Attempt", attemptId.toString()));
        }
        var current = attempt.get();
        if (current.isExpired(Instant.now())) {
            attemptCommandService.handle(new CloseExpiredAttemptsCommand(Instant.now()));
            current = attemptQueryService.handle(new GetAttemptByIdQuery(attemptId)).orElseThrow();
        }
        return ResponseEntity.ok(toResource(current));
    }

    @PutMapping(value = "/{attemptId}/answers", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Save answers",
            description = "Body: an object with the question id as key and the option index as value. Replaces the saved answers. "
                    + "Closed gives 409 with details closed; expired is graded and gives 409 with details expired.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Answers saved",
                    content = @Content(schema = @Schema(implementation = SavedAnswersResource.class))),
            @ApiResponse(responseCode = "400", description = "An answer points to another question or to a missing option"),
            @ApiResponse(responseCode = "404", description = "Attempt not found or not yours"),
            @ApiResponse(responseCode = "409", description = "The attempt is closed or expired")
    })
    public ResponseEntity<?> saveAnswers(@PathVariable Long attemptId, @RequestBody Map<String, Object> body,
                                         Authentication authentication,
                                         @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var answers = new HashMap<String, Integer>();
        for (var entry : body.entrySet()) {
            // Only whole numbers: true, 1.0 or "1" are invalid, like type(v) is int in Django.
            if (!(entry.getValue() instanceof Integer number)) {
                return error(ApplicationError.validationError("answers", "Invalid answers"));
            }
            answers.put(entry.getKey(), number);
        }
        var result = attemptCommandService.handle(new SaveAnswersCommand(userId(authentication), attemptId, answers, Instant.now()));
        return switch (result) {
            case Result.Success<Attempt, ApplicationError> _ -> ResponseEntity.ok(new SavedAnswersResource(true, Instant.now()));
            case Result.Failure<Attempt, ApplicationError> failure -> error(failure.error());
        };
    }

    @PostMapping("/{attemptId}/submissions")
    @Operation(summary = "Submit an attempt", description = "Grades it with its copy of the questions and returns the results. Submitting again changes nothing.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Attempt finished",
                    content = @Content(schema = @Schema(implementation = AttemptResource.class))),
            @ApiResponse(responseCode = "404", description = "Attempt not found or not yours")
    })
    public ResponseEntity<?> submitAttempt(@PathVariable Long attemptId, Authentication authentication,
                                           @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var userId = userId(authentication);
        var wasOpen = attemptQueryService.handle(new GetAttemptByIdQuery(attemptId))
                .filter(found -> found.isOwnedBy(userId) && !found.isFinished()).isPresent();
        var result = attemptCommandService.handle(new FinishAttemptCommand(userId, attemptId));
        return switch (result) {
            case Result.Success<Attempt, ApplicationError>(var attempt) -> {
                if (wasOpen) {
                    auditContextFacade.record(authentication.getName(),
                            "Finaliza evaluación %d: %s%%".formatted(attempt.getId(), String.valueOf(attempt.getScore())));
                }
                yield ResponseEntity.ok(toResource(attempt));
            }
            case Result.Failure<Attempt, ApplicationError> failure -> error(failure.error());
        };
    }

    private AttemptResource toResource(Attempt attempt) {
        var assessment = assessmentQueryService.handle(new GetAssessmentByIdQuery(attempt.getAssessmentId())).orElseThrow();
        return AttemptResourceFromEntityAssembler.toResourceFromEntity(attempt, assessment);
    }

    private Long userId(Authentication authentication) {
        return iamContextFacade.fetchUserIdByUsername(authentication.getName());
    }

    private static ResponseEntity<?> error(ApplicationError error) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(error);
    }
}
