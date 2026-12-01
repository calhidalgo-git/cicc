package com.cicc.platform.overview.interfaces.rest;

import com.cicc.platform.audit.interfaces.acl.AuditContextFacade;
import com.cicc.platform.overview.infrastructure.backup.ContentBackupExporter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Tag(name = "Backups", description = "Content backup in JSON")
public class BackupsController {
    private final ContentBackupExporter contentBackupExporter;
    private final AuditContextFacade auditContextFacade;

    public BackupsController(ContentBackupExporter contentBackupExporter, AuditContextFacade auditContextFacade) {
        this.contentBackupExporter = contentBackupExporter;
        this.auditContextFacade = auditContextFacade;
    }

    @PostMapping(value = "/api/v1/backups", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('export_backup')")
    @Operation(summary = "Export the content backup",
            description = "Content, progress, attempts and audit in JSON, with people by username and without passwords or protected data. "
                    + "Recorded in the audit. Requires export_backup (administrator only).",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "The backup, as an attachment"),
            @ApiResponse(responseCode = "403", description = "Forbidden - export_backup permission required")
    })
    public ResponseEntity<Map<String, Object>> exportBackup(Authentication authentication) {
        var backup = contentBackupExporter.export();
        auditContextFacade.record(authentication.getName(), "Exportación respaldo de contenido");
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("cicc-content-backup.json").build().toString())
                .body(backup);
    }
}
