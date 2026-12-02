package com.cicc.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Request of an administrator to activate or deactivate an account.
 */
@Schema(
    name = "UserActivationRequest",
    description = "Whether the account can sign in",
    example = "{\"active\": false}"
)
public record UserActivationResource(
    @Schema(description = "true lets the person sign in; false blocks the account and its tokens", example = "false")
    Boolean active
) {
}
