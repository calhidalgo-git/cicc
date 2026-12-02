package com.cicc.platform.iam.domain.model.commands;

/**
 * Sign in command
 * <p>
 *     This class represents the command to sign in a user.
 * </p>
 * @param username the username of the user
 * @param password the password of the user
 * @param clientAddress the address of the client, used to lock repeated failures (may be null)
 *
 * @see com.cicc.platform.iam.domain.model.aggregates.User
 * @see com.cicc.platform.iam.domain.model.aggregates.LoginFailure
 */
public record SignInCommand(String username, String password, String clientAddress) {
    public SignInCommand {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("validation.user.username.blank");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("validation.user.password.blank");
        }
    }

    public SignInCommand(String username, String password) {
        this(username, password, null);
    }
}
