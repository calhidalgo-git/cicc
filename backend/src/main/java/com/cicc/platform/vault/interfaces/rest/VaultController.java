package com.cicc.platform.vault.interfaces.rest;

import com.cicc.platform.audit.interfaces.acl.AuditContextFacade;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import com.cicc.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
import com.cicc.platform.vault.application.VaultService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;

/**
 * Protected data of imported content: secrets revealed on demand and encrypted assets.
 */
@RestController
@Tag(name = "Vault", description = "Protected data: secrets and encrypted images of imported content")
public class VaultController {
    private final VaultService vaultService;
    private final AuditContextFacade auditContextFacade;

    public VaultController(VaultService vaultService, AuditContextFacade auditContextFacade) {
        this.vaultService = vaultService;
        this.auditContextFacade = auditContextFacade;
    }

    @PostMapping(value = "/api/v1/secrets/{secretId}/revelations", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('view_secret')")
    @Operation(summary = "Reveal a protected value",
            description = "The lesson shows the mark ⟦secreto:N⟧; this returns its value. Each reveal is audited and the answer is never cached. Requires view_secret.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "The value"),
            @ApiResponse(responseCode = "403", description = "Forbidden - view_secret permission required"),
            @ApiResponse(responseCode = "404", description = "Secret not found"),
            @ApiResponse(responseCode = "500", description = "CICC_DATA_KEY is missing or is not the one that encrypted the data")
    })
    public ResponseEntity<?> revealSecret(@PathVariable @Parameter(description = "Identifier", example = "3") Long secretId,
                                          Authentication authentication) {
        var result = vaultService.reveal(secretId);
        if (result instanceof Result.Success<VaultService.RevealedSecret, ApplicationError>(var revealed)) {
            auditContextFacade.record(authentication.getName(),
                    "Consulta dato protegido %d (%s)".formatted(revealed.secret().getId(), revealed.secret().getContext()));
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("value", revealed.value()));
        }
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                ((Result.Failure<VaultService.RevealedSecret, ApplicationError>) result).error());
    }

    @GetMapping(value = "/api/v1/private-assets/{key}", produces = MediaType.ALL_VALUE)
    @Operation(summary = "Get an encrypted asset",
            description = "Image of imported content, decrypted for any signed-in user. The HTML points to /privado/<key>/; the frontend loads it from here with the token.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "The asset, inline"),
            @ApiResponse(responseCode = "404", description = "Asset not found")
    })
    public ResponseEntity<?> getPrivateAsset(@PathVariable @Parameter(description = "SHA-256 of the content") String key) {
        if (!key.matches("^[0-9a-f]{64}$")) {
            return notFound(key);
        }
        var result = vaultService.readAsset(key);
        if (result instanceof Result.Success<VaultService.AssetContent, ApplicationError>(var asset)) {
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(asset.contentType()))
                    .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                    .body(asset.bytes());
        }
        var error = ((Result.Failure<VaultService.AssetContent, ApplicationError>) result).error();
        var problem = ProblemDetailFromApplicationErrorAssembler.toProblemDetailFromApplicationError(error);
        return ResponseEntity.status(problem.getStatus()).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }

    private static ResponseEntity<?> notFound(String key) {
        var problem = ProblemDetailFromApplicationErrorAssembler.toProblemDetailFromApplicationError(ApplicationError.notFound("PrivateAsset", key));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }
}
