package com.cicc.platform.overview.interfaces.rest;

import com.cicc.platform.audit.interfaces.acl.AuditContextFacade;
import com.cicc.platform.overview.infrastructure.backup.ContentBackupExporter;
import com.cicc.platform.overview.infrastructure.backup.ContentBackupRestorer;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@Tag(name = "Backups", description = "Content backup in JSON")
public class BackupsController {
    private final ContentBackupExporter contentBackupExporter;
    private final ContentBackupRestorer contentBackupRestorer;
    private final AuditContextFacade auditContextFacade;

    public BackupsController(ContentBackupExporter contentBackupExporter, ContentBackupRestorer contentBackupRestorer,
                             AuditContextFacade auditContextFacade) {
        this.contentBackupExporter = contentBackupExporter;
        this.contentBackupRestorer = contentBackupRestorer;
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

    @PostMapping(value = "/api/v1/backups/restorations", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('export_backup')")
    @Operation(summary = "Restore a content backup",
            description = "Only on a database without progress or attempts (a new installation). Replaces the content with the one "
                    + "of the backup, keeping its ids; people go by username and must have an account. The audit of the backup is "
                    + "added. All or nothing. The attachments are not in the backup. Requires export_backup (administrator only).",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Rows restored per table"),
            @ApiResponse(responseCode = "400", description = "Not a CICC content backup, or people without an account; nothing restored"),
            @ApiResponse(responseCode = "403", description = "Forbidden - export_backup permission required"),
            @ApiResponse(responseCode = "409", description = "The database already has progress or attempts")
    })
    public ResponseEntity<?> restoreBackup(Authentication authentication, @RequestParam("file") MultipartFile file) {
        try {
            var restored = contentBackupRestorer.restore(file.getBytes());
            var rows = restored.values().stream().mapToInt(Integer::intValue).sum();
            auditContextFacade.record(authentication.getName(), "Restauración respaldo de contenido: %d filas".formatted(rows));
            return ResponseEntity.ok(Map.of("restored", restored));
        } catch (ContentBackupRestorer.TargetNotEmptyException e) {
            return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                    ApplicationError.conflict("Backup", e.getMessage()));
        } catch (ContentBackupRestorer.InvalidBackupException e) {
            return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                    ApplicationError.validationError("file", e.getMessage()));
        } catch (IOException e) {
            return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                    ApplicationError.validationError("file", "No se pudo leer el archivo."));
        }
    }
}
