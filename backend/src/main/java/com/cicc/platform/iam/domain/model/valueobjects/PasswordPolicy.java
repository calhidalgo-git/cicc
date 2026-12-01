package com.cicc.platform.iam.domain.model.valueobjects;

/**
 * Password policy
 * <p>
 *     The same minimum rules the Django application applies with its password validators:
 *     at least 8 characters, not only digits and different from the username.
 * </p>
 */
public final class PasswordPolicy {
    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 128;

    private PasswordPolicy() {
    }

    /**
     * Validate a raw password.
     *
     * @param password the raw password
     * @param username the username it belongs to
     * @throws IllegalArgumentException with a {@code validation.*} message key when a rule fails
     */
    public static void validate(String password, String username) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("validation.user.password.blank");
        }
        if (password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("validation.user.password.length");
        }
        if (password.chars().allMatch(Character::isDigit)) {
            throw new IllegalArgumentException("validation.user.password.numeric");
        }
        if (username != null && password.equalsIgnoreCase(username)) {
            throw new IllegalArgumentException("validation.user.password.same-as-username");
        }
    }
}
