package com.cicc.platform.iam.domain.model.commands;

import com.cicc.platform.iam.domain.model.entities.Role;
import com.cicc.platform.iam.domain.model.valueobjects.PasswordPolicy;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Create user command
 * <p>
 *     An administrator creates the account of a person. There is no public sign-up.
 * </p>
 * @param username the username, 3 to 50 letters, digits or {@code . @ + - _}
 * @param password the raw password, validated with {@link PasswordPolicy}
 * @param fullName the full name shown in the interface (optional)
 * @param roles the roles of the user; a participant when empty
 *
 * @see com.cicc.platform.iam.domain.model.aggregates.User
 */
public record CreateUserCommand(String username, String password, String fullName, List<Role> roles) {
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9.@+_-]{3,50}$");

    public CreateUserCommand {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("validation.user.username.blank");
        }
        if (!USERNAME.matcher(username).matches()) {
            throw new IllegalArgumentException("validation.user.username.format");
        }
        PasswordPolicy.validate(password, username);
        if (fullName != null && fullName.length() > 150) {
            throw new IllegalArgumentException("validation.user.full-name.length");
        }
    }
}
