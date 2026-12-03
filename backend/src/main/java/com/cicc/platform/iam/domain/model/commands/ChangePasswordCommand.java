package com.cicc.platform.iam.domain.model.commands;

import com.cicc.platform.iam.domain.model.valueobjects.PasswordPolicy;

/**
 * Change password command
 * <p>
 *     Each person changes their own password (decision D13: there is no recovery by email).
 * </p>
 * @param username the username of the signed-in user
 * @param currentPassword the current raw password
 * @param newPassword the new raw password, validated with {@link PasswordPolicy}
 */
public record ChangePasswordCommand(String username, String currentPassword, String newPassword) {
    public ChangePasswordCommand {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("validation.user.username.blank");
        }
        if (currentPassword == null || currentPassword.isBlank()) {
            throw new IllegalArgumentException("validation.user.current-password.blank");
        }
        PasswordPolicy.validate(newPassword, username);
        if (newPassword.equals(currentPassword)) {
            throw new IllegalArgumentException("validation.user.password.unchanged");
        }
    }
}
