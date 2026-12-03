package com.cicc.platform.library.interfaces.rest;

import com.cicc.platform.audit.interfaces.acl.AuditContextFacade;
import com.cicc.platform.learning.interfaces.acl.LearningContextFacade;
import com.cicc.platform.learning.interfaces.acl.LearningContextFacade.LearningPathSummary;
import com.cicc.platform.library.application.commandservices.ResourceCommandService;
import com.cicc.platform.library.application.queryservices.ResourceQueryService;
import com.cicc.platform.library.domain.model.aggregates.Resource;
import com.cicc.platform.library.domain.model.commands.AddResourceVersionCommand;
import com.cicc.platform.library.domain.model.queries.GetResourceByIdQuery;
import com.cicc.platform.library.domain.model.queries.GetResourceVersionByIdQuery;
import com.cicc.platform.library.domain.model.queries.GetResourcesQuery;
import com.cicc.platform.library.domain.model.queries.GetVersionsByResourceIdQuery;
import com.cicc.platform.library.interfaces.rest.resources.CreateResourceResource;
import com.cicc.platform.library.interfaces.rest.resources.ResourceDetailResource;
import com.cicc.platform.library.interfaces.rest.resources.ResourceResource;
import com.cicc.platform.library.interfaces.rest.resources.ResourceVersionResource;
import com.cicc.platform.library.interfaces.rest.transform.ResourceCommandFromResourceAssembler;
import com.cicc.platform.library.interfaces.rest.transform.ResourceResourceFromEntityAssembler;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.storage.FileStorageService;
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
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Library controller: resources, their versions and file downloads.
 * <p>
 *     Participants see published resources only. Users with {@code change_resource} also see the
 *     unpublished ones. Downloads are recorded in the audit, like in Django.
 * </p>
 */
@RestController
@RequestMapping(produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Library", description = "Documents, videos, links and module cards, with versions and downloads")
public class ResourcesController {
    private final ResourceQueryService resourceQueryService;
    private final ResourceCommandService resourceCommandService;
    private final LearningContextFacade learningContextFacade;
    private final AuditContextFacade auditContextFacade;
    private final FileStorageService fileStorageService;

    public ResourcesController(ResourceQueryService resourceQueryService,
                               ResourceCommandService resourceCommandService,
                               LearningContextFacade learningContextFacade,
                               AuditContextFacade auditContextFacade,
                               FileStorageService fileStorageService) {
        this.resourceQueryService = resourceQueryService;
        this.resourceCommandService = resourceCommandService;
        this.learningContextFacade = learningContextFacade;
        this.auditContextFacade = auditContextFacade;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/api/v1/resources")
    @Operation(summary = "Get resources",
            description = "Published resources filtered by text (title, description or area), area and kind. "
                    + "Videoteca is kind=Video, Enlaces is kind=Enlace and each module is its key. "
                    + "With all=true users with change_resource also get the unpublished ones.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Resources retrieved",
                    content = @Content(schema = @Schema(implementation = ResourceResource.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid")
    })
    public ResponseEntity<List<ResourceResource>> getResources(
            @RequestParam(required = false) @Parameter(description = "Text to find", example = "API") String q,
            @RequestParam(required = false) @Parameter(description = "Area", example = "Distribuido") String area,
            @RequestParam(required = false) @Parameter(description = "Kind", example = "Video") String kind,
            @RequestParam(defaultValue = "false") @Parameter(description = "Include unpublished (change_resource only)") boolean all,
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var resources = resourceQueryService.handle(new GetResourcesQuery(q, area, kind, all && canEdit(authentication)));
        return ResponseEntity.ok(toResources(resources));
    }

    @GetMapping("/api/v1/resources/{resourceId}")
    @Operation(summary = "Get a resource with its versions",
            description = "When the resource opens a learning path, learningPathSlug says which one. Unpublished resources give 404 except to change_resource.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Resource retrieved",
                    content = @Content(schema = @Schema(implementation = ResourceDetailResource.class))),
            @ApiResponse(responseCode = "404", description = "Resource not found or not published")
    })
    public ResponseEntity<?> getResourceById(
            @PathVariable @Parameter(description = "Identifier of the resource", example = "3") Long resourceId,
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var resource = resourceQueryService.handle(new GetResourceByIdQuery(resourceId))
                .filter(found -> found.isPublished() || canEdit(authentication));
        if (resource.isEmpty()) {
            return notFound("Resource", resourceId.toString());
        }
        var versions = resourceQueryService.handle(new GetVersionsByResourceIdQuery(resourceId));
        var card = ResourceResourceFromEntityAssembler.toResourceFromEntity(resource.get(), pathOf(resource.get()), versions.size());
        var versionResources = versions.stream().map(ResourceResourceFromEntityAssembler::toResourceFromEntity).toList();
        return ResponseEntity.ok(new ResourceDetailResource(card, versionResources));
    }

    @PostMapping(value = "/api/v1/resources", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('add_resource')")
    @Operation(summary = "Create resource", description = "Requires add_resource.", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Resource created",
                    content = @Content(schema = @Schema(implementation = ResourceResource.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data or unknown area"),
            @ApiResponse(responseCode = "403", description = "Forbidden - add_resource permission required"),
            @ApiResponse(responseCode = "404", description = "Learning path not found")
    })
    public ResponseEntity<?> createResource(
            @RequestBody CreateResourceResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = resourceCommandService.handle(ResourceCommandFromResourceAssembler.toCommandFromResource(resource));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                created -> ResourceResourceFromEntityAssembler.toResourceFromEntity(created, pathOf(created), 0),
                HttpStatus.CREATED);
    }

    @PutMapping(value = "/api/v1/resources/{resourceId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('change_resource')")
    @Operation(summary = "Update resource", description = "Requires change_resource.", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Resource updated",
                    content = @Content(schema = @Schema(implementation = ResourceResource.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data or unknown area"),
            @ApiResponse(responseCode = "403", description = "Forbidden - change_resource permission required"),
            @ApiResponse(responseCode = "404", description = "Resource or learning path not found")
    })
    public ResponseEntity<?> updateResource(
            @PathVariable @Parameter(description = "Identifier of the resource", example = "3") Long resourceId,
            @RequestBody CreateResourceResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = resourceCommandService.handle(ResourceCommandFromResourceAssembler.toCommandFromResource(resourceId, resource));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                updated -> ResourceResourceFromEntityAssembler.toResourceFromEntity(updated, pathOf(updated),
                        resourceQueryService.handle(new GetVersionsByResourceIdQuery(updated.getId())).size()),
                HttpStatus.OK);
    }

    @PostMapping(value = "/api/v1/resources/{resourceId}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('add_resourceversion')")
    @Operation(summary = "Add a version", description = "Multipart form with notes, an optional number (the next one when empty) and an optional file. Requires add_resourceversion.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Version added",
                    content = @Content(schema = @Schema(implementation = ResourceVersionResource.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - add_resourceversion permission required"),
            @ApiResponse(responseCode = "404", description = "Resource not found"),
            @ApiResponse(responseCode = "409", description = "Version number already used")
    })
    public ResponseEntity<?> addVersion(
            @PathVariable @Parameter(description = "Identifier of the resource", example = "3") Long resourceId,
            @RequestParam(required = false) Integer number,
            @RequestParam(required = false) String notes,
            @RequestParam(required = false) MultipartFile file,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        byte[] content = null;
        String fileName = null;
        String contentType = null;
        if (file != null && !file.isEmpty()) {
            try {
                content = file.getBytes();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            fileName = file.getOriginalFilename();
            contentType = file.getContentType();
        }
        var result = resourceCommandService.handle(new AddResourceVersionCommand(resourceId, number, notes, fileName, contentType, content));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                ResourceResourceFromEntityAssembler::toResourceFromEntity, HttpStatus.CREATED);
    }

    @GetMapping(value = "/api/v1/resource-versions/{versionId}/file", produces = MediaType.ALL_VALUE)
    @Operation(summary = "Download the file of a version",
            description = "Only for published resources. The download is recorded in the audit.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "The file, as an attachment"),
            @ApiResponse(responseCode = "404", description = "Version not found, resource not published or version without file")
    })
    public ResponseEntity<?> downloadVersionFile(
            @PathVariable @Parameter(description = "Identifier of the version", example = "5") Long versionId,
            Authentication authentication) {
        var version = resourceQueryService.handle(new GetResourceVersionByIdQuery(versionId))
                .filter(found -> resourceQueryService.handle(new GetResourceByIdQuery(found.getResourceId()))
                        .map(Resource::isPublished).orElse(false))
                .filter(found -> found.hasFile());
        if (version.isEmpty()) {
            return fileNotFound(versionId);
        }
        var bytes = fileStorageService.read(version.get().getFilePath());
        if (bytes.isEmpty()) {
            return fileNotFound(versionId);
        }
        auditContextFacade.record(authentication.getName(),
                "Descarga recurso %d versión %d".formatted(version.get().getResourceId(), version.get().getNumber()));
        var type = version.get().getContentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(version.get().getContentType());
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(version.get().getFileName(), StandardCharsets.UTF_8).build().toString())
                .body(bytes.get());
    }

    private List<ResourceResource> toResources(List<Resource> resources) {
        var counts = resourceQueryService.countVersions(resources.stream().map(Resource::getId).toList());
        return resources.stream()
                .map(resource -> ResourceResourceFromEntityAssembler.toResourceFromEntity(
                        resource, pathOf(resource), counts.getOrDefault(resource.getId(), 0L)))
                .toList();
    }

    private java.util.Optional<LearningPathSummary> pathOf(Resource resource) {
        return learningContextFacade.fetchLearningPathSummary(resource.getLearningPathId());
    }

    private static boolean canEdit(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(authority -> "change_resource".equals(authority.getAuthority()));
    }

    private static ResponseEntity<?> notFound(String resource, String identifier) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(ApplicationError.notFound(resource, identifier));
    }

    /**
     * The download endpoint produces any media type, so its error needs an explicit one to be
     * written as a problem detail.
     */
    private static ResponseEntity<?> fileNotFound(Long versionId) {
        var problem = ProblemDetailFromApplicationErrorAssembler.toProblemDetailFromApplicationError(
                ApplicationError.notFound("ResourceVersion", versionId.toString()));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }
}
