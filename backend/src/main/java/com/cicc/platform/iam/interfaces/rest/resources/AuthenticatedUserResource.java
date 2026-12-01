package com.cicc.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Signed-in user with the JWT to send in the {@code Authorization: Bearer} header.
 */
@Schema(
    name = "AuthenticatedUserResponse",
    description = "Authenticated user information with JWT token",
    example = "{\"id\": 1, \"username\": \"admin\", \"fullName\": \"Administrador\", \"roles\": [\"ROLE_ADMIN\"], \"permissions\": [\"manage_users\"], \"token\": \"eyJhbGciOiJIUzI1NiIs...\"}"
)
public record AuthenticatedUserResource(
    @Schema(description = "User unique identifier", example = "1")
    Long id,

    @Schema(description = "Username", example = "admin")
    String username,

    @Schema(description = "Full name", example = "Administrador")
    String fullName,

    @Schema(description = "Assigned roles", example = "[\"ROLE_ADMIN\"]")
    List<String> roles,

    @Schema(description = "Permission codes granted by the roles", example = "[\"manage_users\"]")
    List<String> permissions,

    @Schema(description = "JWT Bearer token for authentication", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
    String token
) {
}
