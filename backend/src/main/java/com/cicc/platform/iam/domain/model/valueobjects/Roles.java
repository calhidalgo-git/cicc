package com.cicc.platform.iam.domain.model.valueobjects;

import java.util.EnumSet;
import java.util.Set;

import static com.cicc.platform.iam.domain.model.valueobjects.Permissions.*;

/**
 * Roles
 * <p>
 *     The four roles of CICC and the permissions each one grants. The matrix is the same as
 *     {@code hub/services/roles.py} in the Django application (decision D11).
 * </p>
 */
public enum Roles {
    ROLE_PARTICIPANT(EnumSet.noneOf(Permissions.class)),
    ROLE_EDITOR(EnumSet.of(
            VIEW_RESOURCE, ADD_RESOURCE, CHANGE_RESOURCE,
            VIEW_RESOURCE_VERSION, ADD_RESOURCE_VERSION, CHANGE_RESOURCE_VERSION,
            VIEW_LEARNING_PATH, ADD_LEARNING_PATH, CHANGE_LEARNING_PATH,
            VIEW_LESSON, ADD_LESSON, CHANGE_LESSON,
            VIEW_SECTION_PAGE, CHANGE_SECTION_PAGE,
            VIEW_SECRET)),
    ROLE_EVALUATOR(EnumSet.of(
            VIEW_QUESTION, ADD_QUESTION, CHANGE_QUESTION,
            VIEW_ASSESSMENT, ADD_ASSESSMENT, CHANGE_ASSESSMENT,
            VIEW_AUDIT, VIEW_REPORTS, VIEW_SECRET)),
    ROLE_ADMIN(EnumSet.allOf(Permissions.class));

    private final Set<Permissions> permissions;

    Roles(Set<Permissions> permissions) {
        this.permissions = permissions;
    }

    /**
     * Get the permissions granted by this role.
     *
     * @return an unmodifiable set of permissions
     */
    public Set<Permissions> permissions() {
        return Set.copyOf(permissions);
    }
}
