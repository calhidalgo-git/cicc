package com.cicc.platform.content.interfaces.rest;

import com.cicc.platform.content.application.commandservices.SectionPageCommandService;
import com.cicc.platform.content.application.queryservices.SectionPageQueryService;
import com.cicc.platform.content.domain.model.aggregates.SectionPage;
import com.cicc.platform.content.domain.model.commands.UpdateSectionPageCommand;
import com.cicc.platform.content.domain.model.queries.GetSectionPageBySlugQuery;
import com.cicc.platform.content.domain.model.valueobjects.Sections;
import com.cicc.platform.content.interfaces.rest.resources.SectionBlockResource;
import com.cicc.platform.content.interfaces.rest.resources.SectionPageResource;
import com.cicc.platform.content.interfaces.rest.resources.UpdateSectionPageResource;
import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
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
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/section-pages", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Section Pages", description = "Theory of each entry of the menu")
public class SectionPagesController {
    private final SectionPageQueryService sectionPageQueryService;
    private final SectionPageCommandService sectionPageCommandService;
    private final IamContextFacade iamContextFacade;

    public SectionPagesController(SectionPageQueryService sectionPageQueryService,
                                  SectionPageCommandService sectionPageCommandService,
                                  IamContextFacade iamContextFacade) {
        this.sectionPageQueryService = sectionPageQueryService;
        this.sectionPageCommandService = sectionPageCommandService;
        this.iamContextFacade = iamContextFacade;
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get the theory of a section",
            description = "Only for sections the signed-in user can open; the others give 403, like the Django page.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Theory retrieved",
                    content = @Content(schema = @Schema(implementation = SectionPageResource.class))),
            @ApiResponse(responseCode = "403", description = "The role cannot open this section"),
            @ApiResponse(responseCode = "404", description = "Not a section of the menu")
    })
    public ResponseEntity<?> getSectionPage(
            @PathVariable @Parameter(description = "Section", example = "library") String slug,
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var section = Sections.bySlug(slug);
        if (section.isEmpty()) {
            return error(ApplicationError.notFound("SectionPage", slug));
        }
        var authorities = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        if (!section.get().isOpenTo(authorities)) {
            return error(ApplicationError.forbidden("This section is restricted for your role"));
        }
        var page = sectionPageQueryService.handle(new GetSectionPageBySlugQuery(slug));
        if (page.isEmpty()) {
            return error(ApplicationError.notFound("SectionPage", slug));
        }
        return ResponseEntity.ok(toResource(page.get()));
    }

    @PutMapping(value = "/{slug}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('change_sectionpage')")
    @Operation(summary = "Write the theory of a section", description = "Replaces title, introduction and blocks. Requires change_sectionpage.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Theory saved",
                    content = @Content(schema = @Schema(implementation = SectionPageResource.class))),
            @ApiResponse(responseCode = "400", description = "Missing title or a block without title"),
            @ApiResponse(responseCode = "403", description = "Forbidden - change_sectionpage permission required"),
            @ApiResponse(responseCode = "404", description = "Not a section of the menu")
    })
    public ResponseEntity<?> updateSectionPage(
            @PathVariable @Parameter(description = "Section", example = "library") String slug,
            @RequestBody UpdateSectionPageResource resource,
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var blocks = resource.blocks() == null ? List.<UpdateSectionPageCommand.Block>of() : resource.blocks().stream()
                .map(block -> block == null ? null : new UpdateSectionPageCommand.Block(block.title(), block.bodyHtml()))
                .toList();
        var command = new UpdateSectionPageCommand(slug, resource.title(), resource.introHtml(), blocks);
        var userId = iamContextFacade.fetchUserIdByUsername(authentication.getName());
        var result = sectionPageCommandService.handle(command, userId == null || userId == 0L ? null : userId);
        return ResponseEntityAssembler.toResponseEntityFromResult(result, SectionPagesController::toResource, HttpStatus.OK);
    }

    private static SectionPageResource toResource(SectionPage page) {
        var blocks = page.getBlocks().stream()
                .map(block -> new SectionBlockResource(block.getTitle(), block.getBodyHtml().html()))
                .toList();
        return new SectionPageResource(page.getSlug(), page.getTitle(), page.getIntroHtml().html(), blocks, page.isEmpty(),
                page.getOrigin().name(), page.getUpdatedAt());
    }

    private static ResponseEntity<?> error(ApplicationError error) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(error);
    }
}
