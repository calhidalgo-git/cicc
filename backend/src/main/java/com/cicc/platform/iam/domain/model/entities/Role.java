package com.cicc.platform.iam.domain.model.entities;

import com.cicc.platform.iam.domain.model.valueobjects.Permissions;
import com.cicc.platform.iam.domain.model.valueobjects.Roles;
import lombok.*;

import java.util.List;
import java.util.Set;

/**
 * Role domain entity.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@With
@EqualsAndHashCode
@ToString
public class Role {
    private Long id;
    private Roles name;

    public Role(Roles name) {
        this.name = name;
    }

    /**
     * Get the name of the role as a string.
     *
     * @return the name of the role as a string
     */
    public String getStringName() {
        return name.name();
    }

    /**
     * Get the permissions granted by the role.
     *
     * @return the permissions of the role
     */
    public Set<Permissions> getPermissions() {
        return name.permissions();
    }

    /**
     * Get the default role: a new person is a participant.
     *
     * @return the default role
     */
    public static Role getDefaultRole() {
        return new Role(Roles.ROLE_PARTICIPANT);
    }

    /**
     * Get the role from its name.
     *
     * @param name the name of the role
     * @return the role
     * @throws IllegalArgumentException when the name is not a known role
     */
    public static Role toRoleFromName(String name) {
        try {
            return new Role(Roles.valueOf(name));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("validation.user.role.unknown");
        }
    }

    /**
     * Validate the role set.
     *
     * @param roles the role set
     * @return the role set
     */
    public static List<Role> validateRoleSet(List<Role> roles) {
        if (roles == null || roles.isEmpty()) {
            return List.of(getDefaultRole());
        }
        return roles;
    }
}
