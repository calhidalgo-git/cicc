package com.cicc.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Role with the permissions it grants.
 */
@Schema(
    name = "RoleResponse",
    description = "Role information response",
    example = "{\"id\": 3, \"name\": \"ROLE_EVALUATOR\", \"permissions\": [\"view_audit\", \"view_reports\"]}"
)
public record RoleResource(
    @Schema(description = "Role unique identifier", example = "3")
    Long id,

    @Schema(description = "Role name", example = "ROLE_EVALUATOR", allowableValues = {"ROLE_PARTICIPANT", "ROLE_EDITOR", "ROLE_EVALUATOR", "ROLE_ADMIN"})
    String name,

    @Schema(description = "Permission codes granted by the role", example = "[\"view_audit\", \"view_reports\"]")
    List<String> permissions
) {
}
