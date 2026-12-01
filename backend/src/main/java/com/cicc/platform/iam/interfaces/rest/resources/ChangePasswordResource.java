package com.cicc.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Request of the signed-in user to change their own password.
 */
@Schema(
    name = "ChangePasswordRequest",
    description = "Current and new password of the signed-in user",
    example = "{\"currentPassword\": \"Calidad2026!\", \"newPassword\": \"Pruebas2027#\"}"
)
public record ChangePasswordResource(
    @Schema(description = "Current password", example = "Calidad2026!")
    String currentPassword,

    @Schema(description = "New password: at least 8 characters, not only digits", example = "Pruebas2027#", minLength = 8, maxLength = 128)
    String newPassword
) {
}
