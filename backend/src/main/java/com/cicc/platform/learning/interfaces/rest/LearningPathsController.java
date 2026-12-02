package com.cicc.platform.learning.interfaces.rest;

import com.cicc.platform.learning.domain.model.commands.AssignLearningPathTopicCommand;
import com.cicc.platform.learning.interfaces.rest.resources.LearningPathTopicResource;
import com.cicc.platform.learning.application.commandservices.LearningPathCommandService;
import com.cicc.platform.learning.application.commandservices.LessonCommandService;
import com.cicc.platform.learning.application.internal.outboundservices.acl.ExternalIamService;
import com.cicc.platform.learning.application.queryservices.LearningPathQueryService;
import com.cicc.platform.learning.application.queryservices.LessonQueryService;
import com.cicc.platform.learning.application.queryservices.ProgressQueryService;
import com.cicc.platform.learning.domain.model.queries.GetAllLearningPathsQuery;
import com.cicc.platform.learning.domain.model.queries.GetCompletedLessonIdsByUserIdQuery;
import com.cicc.platform.learning.domain.model.queries.GetLearningPathBySlugQuery;
import com.cicc.platform.learning.domain.model.queries.GetLessonsByLearningPathIdQuery;
import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;
import com.cicc.platform.learning.domain.model.valueobjects.Slug;
import com.cicc.platform.learning.interfaces.rest.resources.CreateLearningPathResource;
import com.cicc.platform.learning.interfaces.rest.resources.CreateLessonResource;
import com.cicc.platform.learning.interfaces.rest.resources.LearningPathDetailResource;
import com.cicc.platform.learning.interfaces.rest.resources.LearningPathResource;
import com.cicc.platform.learning.interfaces.rest.resources.LessonDetailResource;
import com.cicc.platform.learning.interfaces.rest.resources.LessonResource;
import com.cicc.platform.learning.interfaces.rest.resources.UpdateLearningPathResource;
import com.cicc.platform.learning.interfaces.rest.transform.LearningPathCommandFromResourceAssembler;
import com.cicc.platform.learning.interfaces.rest.transform.LearningPathResourceFromEntityAssembler;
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
import java.util.Set;

/**
 * Learning paths controller.
 * <p>
 *     Any signed-in user reads the catalog, the cover of a path and its lessons, with their own
 *     progress. Editing requires {@code add_learningpath}, {@code change_learningpath} or
 *     {@code add_lesson} (Editor and Administrator).
 * </p>
 */
@RestController
@RequestMapping(value = "/api/v1/learning-paths", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Learning Paths", description = "Courses made of ordered lessons, with the progress of each person")
public class LearningPathsController {
    private final LearningPathQueryService learningPathQueryService;
    private final LearningPathCommandService learningPathCommandService;
    private final LessonQueryService lessonQueryService;
    private final LessonCommandService lessonCommandService;
    private final ProgressQueryService progressQueryService;
    private final ExternalIamService externalIamService;

    public LearningPathsController(LearningPathQueryService learningPathQueryService,
                                   LearningPathCommandService learningPathCommandService,
                                   LessonQueryService lessonQueryService,
                                   LessonCommandService lessonCommandService,
                                   ProgressQueryService progressQueryService,
                                   ExternalIamService externalIamService) {
        this.learningPathQueryService = learningPathQueryService;
        this.learningPathCommandService = learningPathCommandService;
        this.lessonQueryService = lessonQueryService;
        this.lessonCommandService = lessonCommandService;
        this.progressQueryService = progressQueryService;
        this.externalIamService = externalIamService;
    }

    @GetMapping
    @Operation(summary = "Get all learning paths",
            description = "Catalog ordered by position, with the progress of the signed-in user. With topic, only the paths of that topic of the library.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Learning paths retrieved",
                    content = @Content(schema = @Schema(implementation = LearningPathResource.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid")
    })
    public ResponseEntity<List<LearningPathResource>> getAllLearningPaths(
            Authentication authentication,
            @RequestParam(value = "topic", required = false) @Parameter(description = "Topic of the library", example = "mainframe") String topic,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var completed = completedLessonIds(authentication);
        var resources = learningPathQueryService.handle(new GetAllLearningPathsQuery()).stream()
                .filter(path -> topic == null || topic.isBlank() || topic.equals(path.getTopic()))
                .map(path -> LearningPathResourceFromEntityAssembler.toResourceFromEntity(
                        path, lessonQueryService.handle(new GetLessonsByLearningPathIdQuery(new LearningPathId(path.getId()))), completed))
                .toList();
        return ResponseEntity.ok(resources);
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get a learning path by slug", description = "Cover of the path: introduction, lessons and progress of the signed-in user.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Learning path retrieved",
                    content = @Content(schema = @Schema(implementation = LearningPathDetailResource.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
            @ApiResponse(responseCode = "404", description = "Learning path not found")
    })
    public ResponseEntity<?> getLearningPathBySlug(
            @PathVariable @Parameter(description = "Address of the path", example = "fundamentos-qa") String slug,
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var path = learningPathQueryService.handle(new GetLearningPathBySlugQuery(new Slug(slug)));
        if (path.isEmpty()) {
            return notFound("LearningPath", slug);
        }
        var lessons = lessonQueryService.handle(new GetLessonsByLearningPathIdQuery(new LearningPathId(path.get().getId())));
        return ResponseEntity.ok(LearningPathResourceFromEntityAssembler.toDetailResourceFromEntity(
                path.get(), lessons, completedLessonIds(authentication)));
    }

    @GetMapping("/{slug}/lessons/{position}")
    @Operation(summary = "Get a lesson of a learning path", description = "Lesson to read, with the previous and next positions and whether it is completed.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lesson retrieved",
                    content = @Content(schema = @Schema(implementation = LessonDetailResource.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
            @ApiResponse(responseCode = "404", description = "Learning path or lesson not found")
    })
    public ResponseEntity<?> getLessonOfLearningPath(
            @PathVariable @Parameter(description = "Address of the path", example = "fundamentos-qa") String slug,
            @PathVariable @Parameter(description = "Position of the lesson in the path", example = "1") int position,
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var path = learningPathQueryService.handle(new GetLearningPathBySlugQuery(new Slug(slug)));
        if (path.isEmpty()) {
            return notFound("LearningPath", slug);
        }
        var lessons = lessonQueryService.handle(new GetLessonsByLearningPathIdQuery(new LearningPathId(path.get().getId())));
        for (int index = 0; index < lessons.size(); index++) {
            if (lessons.get(index).getPosition() == position) {
                return ResponseEntity.ok(LessonResourceFromEntityAssembler.toDetailResourceFromEntity(
                        path.get(), lessons, index, completedLessonIds(authentication)));
            }
        }
        return notFound("Lesson", "%s/%d".formatted(slug, position));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('add_learningpath')")
    @Operation(summary = "Create learning path", description = "Creates a local path. The slugs of the official courses are reserved. Requires add_learningpath.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Learning path created",
                    content = @Content(schema = @Schema(implementation = LearningPathResource.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - add_learningpath permission required"),
            @ApiResponse(responseCode = "409", description = "Slug already used"),
            @ApiResponse(responseCode = "422", description = "Slug reserved for an official course")
    })
    public ResponseEntity<?> createLearningPath(
            @RequestBody CreateLearningPathResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = learningPathCommandService.handle(LearningPathCommandFromResourceAssembler.toCommandFromResource(resource));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                path -> LearningPathResourceFromEntityAssembler.toResourceFromEntity(path, List.of(), Set.of()),
                HttpStatus.CREATED);
    }

    @PutMapping(value = "/{learningPathId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('change_learningpath')")
    @Operation(summary = "Update learning path", description = "Updates a path. An official course keeps its slug. Requires change_learningpath.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Learning path updated",
                    content = @Content(schema = @Schema(implementation = LearningPathResource.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - change_learningpath permission required"),
            @ApiResponse(responseCode = "404", description = "Learning path not found"),
            @ApiResponse(responseCode = "409", description = "Slug already used"),
            @ApiResponse(responseCode = "422", description = "The slug of an official course cannot change, or the new slug is reserved")
    })
    public ResponseEntity<?> updateLearningPath(
            @PathVariable @Parameter(description = "Identifier of the path", example = "1") Long learningPathId,
            @RequestBody UpdateLearningPathResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = learningPathCommandService.handle(LearningPathCommandFromResourceAssembler.toCommandFromResource(learningPathId, resource));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                path -> LearningPathResourceFromEntityAssembler.toResourceFromEntity(
                        path, lessonQueryService.handle(new GetLessonsByLearningPathIdQuery(new LearningPathId(path.getId()))), Set.of()),
                HttpStatus.OK);
    }

    @PutMapping(value = "/{learningPathId}/topic", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('change_learningpath')")
    @Operation(summary = "Place a path in a topic of the library",
            description = "The topic is a section that hangs from the library (mainframe, distributed, tools, ...); null takes the path out. "
                    + "Requires change_learningpath.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Learning path updated",
                    content = @Content(schema = @Schema(implementation = LearningPathResource.class))),
            @ApiResponse(responseCode = "400", description = "Not a topic of the library"),
            @ApiResponse(responseCode = "403", description = "Forbidden - change_learningpath permission required"),
            @ApiResponse(responseCode = "404", description = "Learning path not found")
    })
    public ResponseEntity<?> assignTopic(
            @PathVariable @Parameter(description = "Identifier of the path", example = "1") Long learningPathId,
            @RequestBody LearningPathTopicResource resource) {
        var command = new AssignLearningPathTopicCommand(learningPathId, resource == null ? null : resource.topic());
        return ResponseEntityAssembler.toResponseEntityFromResult(learningPathCommandService.handle(command),
                path -> LearningPathResourceFromEntityAssembler.toResourceFromEntity(
                        path, lessonQueryService.handle(new GetLessonsByLearningPathIdQuery(new LearningPathId(path.getId()))), Set.of()),
                HttpStatus.OK);
    }

    @PostMapping(value = "/{learningPathId}/lessons", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('add_lesson')")
    @Operation(summary = "Create lesson", description = "Adds a lesson to a path. The position must be free. Requires add_lesson.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Lesson created",
                    content = @Content(schema = @Schema(implementation = LessonResource.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - add_lesson permission required"),
            @ApiResponse(responseCode = "404", description = "Learning path not found"),
            @ApiResponse(responseCode = "409", description = "Position already used in the path")
    })
    public ResponseEntity<?> createLesson(
            @PathVariable @Parameter(description = "Identifier of the path", example = "1") Long learningPathId,
            @RequestBody CreateLessonResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = lessonCommandService.handle(LessonCommandFromResourceAssembler.toCommandFromResource(learningPathId, resource));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                LessonResourceFromEntityAssembler::toResourceFromEntity, HttpStatus.CREATED);
    }

    private Set<Long> completedLessonIds(Authentication authentication) {
        return externalIamService.fetchUserIdByUsername(authentication.getName())
                .map(userId -> progressQueryService.handle(new GetCompletedLessonIdsByUserIdQuery(userId)))
                .orElse(Set.of());
    }

    private static ResponseEntity<?> notFound(String resource, String identifier) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                ApplicationError.notFound(resource, identifier));
    }
}
