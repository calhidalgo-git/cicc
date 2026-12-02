package com.cicc.platform.overview.interfaces.rest;

import com.cicc.platform.content.interfaces.acl.ContentContextFacade;
import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
import com.cicc.platform.learning.interfaces.acl.LearningContextFacade;
import com.cicc.platform.overview.interfaces.rest.resources.KnowledgeTopicResource;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * The knowledge of the area inside the library: each topic works like a course made of the
 * learning paths placed in it, with the progress of the signed-in user.
 */
@RestController
@Tag(name = "Knowledge topics", description = "Topics of the knowledge of the area, inside the library")
public class KnowledgeTopicsController {
    private final ContentContextFacade contentContextFacade;
    private final LearningContextFacade learningContextFacade;
    private final IamContextFacade iamContextFacade;

    public KnowledgeTopicsController(ContentContextFacade contentContextFacade, LearningContextFacade learningContextFacade,
                                     IamContextFacade iamContextFacade) {
        this.contentContextFacade = contentContextFacade;
        this.learningContextFacade = learningContextFacade;
        this.iamContextFacade = iamContextFacade;
    }

    @GetMapping(value = "/api/v1/knowledge-topics", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get the topics of the knowledge of the area",
            description = "Each section that hangs from the library, in menu order, with its learning paths and the progress of the "
                    + "signed-in user. A topic without paths has only its theory (GET /api/v1/section-pages/{slug}).",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Topics retrieved",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = KnowledgeTopicResource.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid")
    })
    public ResponseEntity<List<KnowledgeTopicResource>> getKnowledgeTopics(Authentication authentication) {
        var userId = iamContextFacade.fetchUserIdByUsername(authentication.getName());
        var byTopic = learningContextFacade.pathsWithTopic(userId).stream()
                .collect(Collectors.groupingBy(LearningContextFacade.TopicPath::topic));
        var topics = contentContextFacade.knowledgeTopics().stream()
                .map(topic -> {
                    var paths = byTopic.getOrDefault(topic.slug(), List.of()).stream()
                            .map(path -> new KnowledgeTopicResource.Course(path.id(), path.slug(), path.title(), path.area(),
                                    path.lessonCount(), path.completedCount(), percent(path.completedCount(), path.lessonCount())))
                            .toList();
                    var lessons = paths.stream().mapToInt(KnowledgeTopicResource.Course::lessonCount).sum();
                    var done = paths.stream().mapToInt(KnowledgeTopicResource.Course::completedCount).sum();
                    return new KnowledgeTopicResource(topic.slug(), topic.label(), paths, lessons, done, percent(done, lessons));
                })
                .toList();
        return ResponseEntity.ok(topics);
    }

    private static int percent(int done, int total) {
        return total == 0 ? 0 : (int) Math.round(100.0 * done / total);
    }
}
