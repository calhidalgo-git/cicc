package com.cicc.platform.audit.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Date;

/**
 * Audit record with the username of who acted.
 */
@Schema(
    name = "AuditRecordResponse",
    description = "Audit record with the username of who acted",
    example = "{\"id\": 12, \"username\": \"ana\", \"action\": \"Descarga recurso 3 versión 1\", \"createdAt\": \"2026-11-30T15:04:05.000+00:00\"}"
)
public record AuditRecordResource(
    @Schema(description = "Identifier", example = "12")
    Long id,

    @Schema(description = "Username, or empty when the account no longer exists", example = "ana")
    String username,

    @Schema(description = "What happened", example = "Descarga recurso 3 versión 1")
    String action,

    @Schema(description = "When it happened")
    Date createdAt
) {
}
