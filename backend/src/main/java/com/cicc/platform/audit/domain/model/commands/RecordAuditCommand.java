package com.cicc.platform.audit.domain.model.commands;

/**
 * Record audit command.
 *
 * @param userId the user who acted, or null
 * @param action what happened; cut to 200 characters, like the Django column
 */
public record RecordAuditCommand(Long userId, String action) {
    public static final int MAX_ACTION_LENGTH = 200;

    public RecordAuditCommand {
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("validation.audit.action.blank");
        }
        action = action.length() > MAX_ACTION_LENGTH ? action.substring(0, MAX_ACTION_LENGTH) : action;
    }
}
