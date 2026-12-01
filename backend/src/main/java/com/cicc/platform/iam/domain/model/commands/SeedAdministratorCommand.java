package com.cicc.platform.iam.domain.model.commands;

/**
 * Seed administrator command
 * <p>
 *     Creates the first administrator at start-up when the user does not exist yet.
 *     It replaces {@code manage.py createsuperuser} of the Django application.
 * </p>
 * @param username the username of the administrator
 * @param password the raw password of the administrator
 */
public record SeedAdministratorCommand(String username, String password) {
    public SeedAdministratorCommand {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("validation.user.username.blank");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("validation.user.password.blank");
        }
    }
}
