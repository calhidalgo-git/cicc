package com.cicc.platform.iam.domain.model.commands;

/**
 * Command to activate or deactivate an account.
 * <p>
 *     An inactive user cannot sign in and loses access with the tokens already issued.
 *     Accounts are never deleted, so their progress, attempts and audit records are kept.
 * </p>
 *
 * @param userId the account to change
 * @param active true to let the user sign in, false to stop it
 * @param requestedBy username of the administrator that asks for the change
 */
public record SetUserActiveCommand(Long userId, Boolean active, String requestedBy) {
    public SetUserActiveCommand {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("validation.user.id.invalid");
        }
        if (active == null) {
            throw new IllegalArgumentException("validation.user.active.null");
        }
    }
}
