package com.cicc.platform.content.interfaces.rest;

import com.cicc.platform.content.domain.model.valueobjects.Sections;
import com.cicc.platform.content.interfaces.rest.resources.SectionResource;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/navigation", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Navigation", description = "The menu of CICC")
public class NavigationController {

    @GetMapping
    @Operation(summary = "Get the menu", description = "Sections the signed-in user can open, in menu order (NAV and GATES of Django).",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Menu retrieved",
                    content = @Content(schema = @Schema(implementation = SectionResource.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid")
    })
    public ResponseEntity<List<SectionResource>> getNavigation(
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var authorities = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        var sections = Sections.visibleTo(authorities).stream()
                .map(section -> new SectionResource(section.slug(), section.label(), section.icon(), section.group(), section.parent()))
                .toList();
        return ResponseEntity.ok(sections);
    }
}
