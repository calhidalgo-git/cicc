package com.cicc.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * User information response. The permissions are the union of the permissions of the roles.
 */
@Schema(
    name = "UserResponse",
    description = "User information response",
    example = "{\"id\": 2, \"username\": \"ana.torres\", \"fullName\": \"Ana Torres\", \"active\": true, \"roles\": [\"ROLE_EDITOR\"], \"permissions\": [\"change_lesson\", \"view_lesson\"]}"
)
public record UserResource(
    @Schema(description = "User unique identifier", example = "2")
    Long id,

    @Schema(description = "Username", example = "ana.torres")
    String username,

    @Schema(description = "Full name", example = "Ana Torres")
    String fullName,

    @Schema(description = "Whether the user can sign in", example = "true")
    boolean active,

    @Schema(description = "Assigned roles", example = "[\"ROLE_EDITOR\"]")
    List<String> roles,

    @Schema(description = "Permission codes granted by the roles", example = "[\"change_lesson\", \"view_lesson\"]")
    List<String> permissions
) {
}
