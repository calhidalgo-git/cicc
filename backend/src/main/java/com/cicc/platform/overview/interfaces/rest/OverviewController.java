package com.cicc.platform.overview.interfaces.rest;

import com.cicc.platform.assessment.interfaces.acl.AssessmentContextFacade;
import com.cicc.platform.content.interfaces.acl.ContentContextFacade;
import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
import com.cicc.platform.learning.interfaces.acl.LearningContextFacade;
import com.cicc.platform.learning.interfaces.acl.LearningContextFacade.LearningPathSummary;
import com.cicc.platform.library.interfaces.acl.LibraryContextFacade;
import com.cicc.platform.library.interfaces.acl.LibraryContextFacade.ResourceSummary;
import com.cicc.platform.overview.interfaces.rest.resources.DashboardResource;
import com.cicc.platform.overview.interfaces.rest.resources.SearchResultsResource;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Read models that combine several contexts through their facades: the global search and the
 * dashboard. This package has no domain of its own.
 */
@RestController
@Tag(name = "Overview", description = "Global search and dashboard")
public class OverviewController {
    private final LibraryContextFacade libraryContextFacade;
    private final LearningContextFacade learningContextFacade;
    private final ContentContextFacade contentContextFacade;
    private final AssessmentContextFacade assessmentContextFacade;
    private final IamContextFacade iamContextFacade;

    public OverviewController(LibraryContextFacade libraryContextFacade, LearningContextFacade learningContextFacade,
                              ContentContextFacade contentContextFacade, AssessmentContextFacade assessmentContextFacade,
                              IamContextFacade iamContextFacade) {
        this.libraryContextFacade = libraryContextFacade;
        this.learningContextFacade = learningContextFacade;
        this.contentContextFacade = contentContextFacade;
        this.assessmentContextFacade = assessmentContextFacade;
        this.iamContextFacade = iamContextFacade;
    }

    @GetMapping(value = "/api/v1/search", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Global search",
            description = "Text in resources, lessons, learning paths, theory of the sections the person can open and assessments. Without text every group is empty.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = @ApiResponse(responseCode = "200", description = "Results",
            content = @Content(schema = @Schema(implementation = SearchResultsResource.class))))
    public ResponseEntity<SearchResultsResource> search(
            @RequestParam(defaultValue = "") @Parameter(description = "Text to find", example = "batch") String q,
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var text = q.strip();
        if (text.isEmpty()) {
            return ResponseEntity.ok(new SearchResultsResource("", List.of(), List.of(), List.of(), List.of(), List.of()));
        }
        var pathSlugs = new HashMap<Long, Optional<LearningPathSummary>>();
        var resources = libraryContextFacade.searchPublished(text).stream()
                .map(resource -> toResourceMatch(resource, pathSlugs))
                .toList();
        var lessons = learningContextFacade.searchLessons(text).stream()
                .map(lesson -> new SearchResultsResource.LessonMatch(lesson.id(), lesson.title(), lesson.position(),
                        lesson.learningPathSlug(), lesson.learningPathTitle()))
                .toList();
        var paths = learningContextFacade.searchPaths(text).stream()
                .map(path -> new SearchResultsResource.PathMatch(path.id(), path.slug(), path.title()))
                .toList();
        var authorities = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        var theory = contentContextFacade.searchTheory(text, authorities).stream()
                .map(match -> new SearchResultsResource.TheoryMatch(match.slug(), match.title()))
                .toList();
        var assessments = assessmentContextFacade.searchAssessments(text).stream()
                .map(match -> new SearchResultsResource.AssessmentMatch(match.id(), match.title(), match.area(), match.questionCount()))
                .toList();
        return ResponseEntity.ok(new SearchResultsResource(text, resources, lessons, paths, theory, assessments));
    }

    @GetMapping(value = "/api/v1/dashboard", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get the overview", description = "Figures of the Django dashboard for the signed-in person.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = @ApiResponse(responseCode = "200", description = "Overview",
            content = @Content(schema = @Schema(implementation = DashboardResource.class))))
    public ResponseEntity<DashboardResource> dashboard(
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var userId = iamContextFacade.fetchUserIdByUsername(authentication.getName());
        var paths = learningContextFacade.pathsWithLessonCounts();
        var assessments = assessmentContextFacade.summaries();
        var passed = new HashSet<>(assessmentContextFacade.passedAssessmentIds(userId));
        var recommended = assessments.stream().filter(summary -> !passed.contains(summary.id())).findFirst()
                .or(() -> assessments.stream().findFirst())
                .map(summary -> new DashboardResource.RecommendedAssessment(summary.id(), summary.title(), summary.area(), summary.questionCount()))
                .orElse(null);
        var areas = libraryContextFacade.areasWithPublishedResources();
        var pathSlugs = new HashMap<Long, Optional<LearningPathSummary>>();
        var resources = libraryContextFacade.published().stream()
                .map(resource -> {
                    var match = toResourceMatch(resource, pathSlugs);
                    return new DashboardResource.ResourceCard(match.id(), match.displayTitle(), match.area(), match.displayKind(), match.learningPathSlug());
                })
                .toList();
        var pathCards = paths.stream()
                .map(path -> new DashboardResource.PathCard(path.id(), path.slug(), path.title(), path.area(), path.description(), path.lessonCount()))
                .toList();
        return ResponseEntity.ok(new DashboardResource(
                libraryContextFacade.countAll(),
                learningContextFacade.countCompletedLessons(userId),
                assessments.size(),
                paths.stream().mapToLong(LearningContextFacade.PathWithLessons::lessonCount).sum(),
                areas.size(),
                areas,
                recommended,
                pathCards,
                resources));
    }

    private SearchResultsResource.ResourceMatch toResourceMatch(ResourceSummary resource, Map<Long, Optional<LearningPathSummary>> cache) {
        var path = resource.learningPathId() == null
                ? Optional.<LearningPathSummary>empty()
                : cache.computeIfAbsent(resource.learningPathId(), learningContextFacade::fetchLearningPathSummary);
        return new SearchResultsResource.ResourceMatch(resource.id(), resource.title(),
                path.map(LearningPathSummary::title).orElse(resource.title()), resource.area(), resource.displayKind(),
                path.map(LearningPathSummary::slug).orElse(null));
    }
}
