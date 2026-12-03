package com.cicc.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Request to create the account of a person. Only an administrator can send it.
 */
@Schema(
    name = "CreateUserRequest",
    description = "Account created by an administrator",
    example = "{\"username\": \"ana.torres\", \"password\": \"Calidad2026!\", \"fullName\": \"Ana Torres\", \"roles\": [\"ROLE_PARTICIPANT\"]}"
)
public record CreateUserResource(
    @Schema(description = "Username: 3 to 50 letters, digits or . @ + - _", example = "ana.torres", minLength = 3, maxLength = 50)
    String username,

    @Schema(description = "Initial password: at least 8 characters, not only digits", example = "Calidad2026!", minLength = 8, maxLength = 128)
    String password,

    @Schema(description = "Full name shown in the interface", example = "Ana Torres", maxLength = 150)
    String fullName,

    @Schema(
        description = "Roles to assign. A participant when empty",
        example = "[\"ROLE_PARTICIPANT\"]",
        allowableValues = {"ROLE_PARTICIPANT", "ROLE_EDITOR", "ROLE_EVALUATOR", "ROLE_ADMIN"}
    )
    List<String> roles
) {
}
