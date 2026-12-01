package com.cicc.platform.audit.interfaces.rest;

import com.cicc.platform.audit.application.queryservices.AuditQueryService;
import com.cicc.platform.audit.domain.model.queries.GetRecentAuditRecordsQuery;
import com.cicc.platform.audit.interfaces.rest.resources.AuditRecordResource;
import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/audit-records", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Audit", description = "What each person did: downloads, assessments, exports and protected data")
public class AuditRecordsController {
    private final AuditQueryService auditQueryService;
    private final IamContextFacade iamContextFacade;

    public AuditRecordsController(AuditQueryService auditQueryService, IamContextFacade iamContextFacade) {
        this.auditQueryService = auditQueryService;
        this.iamContextFacade = iamContextFacade;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('view_audit')")
    @Operation(summary = "Get recent audit records", description = "Newest first; 100 by default, like the Django audit page. Requires view_audit.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Audit records retrieved",
                    content = @Content(schema = @Schema(implementation = AuditRecordResource.class))),
            @ApiResponse(responseCode = "400", description = "Limit out of range (1 to 500)"),
            @ApiResponse(responseCode = "403", description = "Forbidden - view_audit permission required")
    })
    public ResponseEntity<List<AuditRecordResource>> getRecentAuditRecords(
            @RequestParam(defaultValue = "100") @Parameter(description = "How many records, 1 to 500", example = "100") int limit,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var usernames = new HashMap<Long, String>();
        var resources = auditQueryService.handle(new GetRecentAuditRecordsQuery(limit)).stream()
                .map(record -> new AuditRecordResource(
                        record.getId(),
                        record.getUserId() == null ? "" : usernames.computeIfAbsent(record.getUserId(), iamContextFacade::fetchUsernameByUserId),
                        record.getAction(),
                        record.getCreatedAt()))
                .toList();
        return ResponseEntity.ok(resources);
    }
}
