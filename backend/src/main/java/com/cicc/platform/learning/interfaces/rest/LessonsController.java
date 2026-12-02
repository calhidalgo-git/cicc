package com.cicc.platform.learning.interfaces.rest;

import com.cicc.platform.learning.application.commandservices.LessonCommandService;
import com.cicc.platform.learning.application.commandservices.ProgressCommandService;
import com.cicc.platform.learning.application.internal.outboundservices.acl.ExternalIamService;
import com.cicc.platform.learning.application.queryservices.LearningPathQueryService;
import com.cicc.platform.learning.application.queryservices.LessonQueryService;
import com.cicc.platform.learning.application.queryservices.ProgressQueryService;
import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.commands.MoveLessonCommand;
import com.cicc.platform.learning.domain.model.commands.CompleteLessonCommand;
import com.cicc.platform.learning.domain.model.queries.GetAllLearningPathsQuery;
import com.cicc.platform.learning.domain.model.queries.GetAllLessonsQuery;
import com.cicc.platform.learning.domain.model.queries.GetCompletedLessonIdsByUserIdQuery;
import com.cicc.platform.learning.domain.model.valueobjects.LessonId;
import com.cicc.platform.learning.interfaces.rest.resources.LessonCompletionResource;
import com.cicc.platform.learning.interfaces.rest.resources.LessonListItemResource;
import com.cicc.platform.learning.interfaces.rest.resources.LessonResource;
import com.cicc.platform.learning.interfaces.rest.resources.MoveLessonResource;
import com.cicc.platform.learning.interfaces.rest.resources.UpdateLessonResource;
import com.cicc.platform.learning.interfaces.rest.transform.LessonCommandFromResourceAssembler;
import com.cicc.platform.learning.interfaces.rest.transform.LessonResourceFromEntityAssembler;
import com.cicc.platform.shared.application.result.ApplicationError;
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

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Lessons controller: the list of every lesson, editing and marking a lesson as completed.
 */
@RestController
@RequestMapping(value = "/api/v1/lessons", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Lessons", description = "Lessons of every path and the progress of each person")
public class LessonsController {
    private final LessonQueryService lessonQueryService;
    private final LessonCommandService lessonCommandService;
    private final LearningPathQueryService learningPathQueryService;
    private final ProgressQueryService progressQueryService;
    private final ProgressCommandService progressCommandService;
    private final ExternalIamService externalIamService;

    public LessonsController(LessonQueryService lessonQueryService,
                             LessonCommandService lessonCommandService,
                             LearningPathQueryService learningPathQueryService,
                             ProgressQueryService progressQueryService,
                             ProgressCommandService progressCommandService,
                             ExternalIamService externalIamService) {
        this.lessonQueryService = lessonQueryService;
        this.lessonCommandService = lessonCommandService;
        this.learningPathQueryService = learningPathQueryService;
        this.progressQueryService = progressQueryService;
        this.progressCommandService = progressCommandService;
        this.externalIamService = externalIamService;
    }

    @GetMapping
    @Operation(summary = "Get all lessons", description = "Every lesson ordered by path and position, with the progress of the signed-in user.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lessons retrieved",
                    content = @Content(schema = @Schema(implementation = LessonListItemResource.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid")
    })
    public ResponseEntity<List<LessonListItemResource>> getAllLessons(
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        Map<Long, LearningPath> paths = learningPathQueryService.handle(new GetAllLearningPathsQuery()).stream()
                .collect(Collectors.toMap(LearningPath::getId, Function.identity()));
        var completed = completedLessonIds(authentication);
        var resources = lessonQueryService.handle(new GetAllLessonsQuery()).stream()
                .filter(lesson -> paths.containsKey(lesson.getLearningPathId().value()))
                .map(lesson -> LessonResourceFromEntityAssembler.toListItemResourceFromEntity(
                        lesson, paths.get(lesson.getLearningPathId().value()), completed))
                .toList();
        return ResponseEntity.ok(resources);
    }

    @PutMapping(value = "/{lessonId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('change_lesson')")
    @Operation(summary = "Update lesson", description = "Changes title, content and position. An official lesson keeps its mark. Requires change_lesson.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lesson updated",
                    content = @Content(schema = @Schema(implementation = LessonResource.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - change_lesson permission required"),
            @ApiResponse(responseCode = "404", description = "Lesson not found"),
            @ApiResponse(responseCode = "409", description = "Position already used in the path")
    })
    public ResponseEntity<?> updateLesson(
            @PathVariable @Parameter(description = "Identifier of the lesson", example = "7") Long lessonId,
            @RequestBody UpdateLessonResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = lessonCommandService.handle(LessonCommandFromResourceAssembler.toCommandFromResource(lessonId, resource));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                LessonResourceFromEntityAssembler::toResourceFromEntity, HttpStatus.OK);
    }

    @PutMapping(value = "/{lessonId}/learning-path", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('change_lesson')")
    @Operation(summary = "Move lesson to another path",
            description = "The progress of the people goes with the lesson. An official lesson stays in its course. Requires change_lesson.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lesson moved",
                    content = @Content(schema = @Schema(implementation = LessonResource.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - change_lesson permission required"),
            @ApiResponse(responseCode = "404", description = "Lesson or path not found"),
            @ApiResponse(responseCode = "409", description = "Position already used in the destination path"),
            @ApiResponse(responseCode = "422", description = "Official lessons stay in their course")
    })
    public ResponseEntity<?> moveLesson(
            @PathVariable @Parameter(description = "Lesson id", example = "12", required = true) Long lessonId,
            @RequestBody MoveLessonResource resource
    ) {
        var command = new MoveLessonCommand(
                lessonId, resource.learningPathId(), resource.position() == null ? 0 : resource.position());
        return ResponseEntityAssembler.toResponseEntityFromResult(
                lessonCommandService.handle(command), LessonResourceFromEntityAssembler::toResourceFromEntity, HttpStatus.OK);
    }

    @PostMapping("/{lessonId}/completions")
    @Operation(summary = "Complete a lesson", description = "Marks the lesson as completed for the signed-in user. Doing it again changes nothing.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lesson completed",
                    content = @Content(schema = @Schema(implementation = LessonCompletionResource.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
            @ApiResponse(responseCode = "404", description = "Lesson not found")
    })
    public ResponseEntity<?> completeLesson(
            @PathVariable @Parameter(description = "Identifier of the lesson", example = "7") Long lessonId,
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var userId = externalIamService.fetchUserIdByUsername(authentication.getName());
        if (userId.isEmpty()) {
            return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                    ApplicationError.notFound("User", authentication.getName()));
        }
        var result = progressCommandService.handle(new CompleteLessonCommand(userId.get(), new LessonId(lessonId)));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                progress -> new LessonCompletionResource(progress.getLessonId().value(), true), HttpStatus.OK);
    }

    private Set<Long> completedLessonIds(Authentication authentication) {
        return externalIamService.fetchUserIdByUsername(authentication.getName())
                .map(userId -> progressQueryService.handle(new GetCompletedLessonIdsByUserIdQuery(userId)))
                .orElse(Set.of());
    }
}
