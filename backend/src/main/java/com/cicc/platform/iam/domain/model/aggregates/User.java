package com.cicc.platform.iam.domain.model.aggregates;

import com.cicc.platform.iam.domain.model.entities.Role;
import com.cicc.platform.iam.domain.model.valueobjects.Permissions;
import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * User aggregate root.
 * <p>
 *     A person with an account in CICC. Accounts are created by an administrator; there is
 *     no public sign-up (decision D11). An inactive user cannot sign in.
 * </p>
 */
@Getter
public class User extends AbstractDomainAggregateRoot<User> {
    private Long id;
    private String username;
    private String password;
    private String fullName;
    private boolean active;
    private Set<Role> roles;

    public User() {
        this.roles = new HashSet<>();
        this.active = true;
    }

    public User(String username, String password, String fullName) {
        this.username = username;
        this.password = password;
        this.fullName = fullName == null ? "" : fullName.trim();
        this.active = true;
        this.roles = new HashSet<>();
    }

    public User(String username, String password, String fullName, List<Role> roles) {
        this(username, password, fullName);
        addRoles(roles);
    }

    /**
     * Reconstitutes an existing user from the persistence state.
     *
     * @param id The unique identifier.
     * @param username The username.
     * @param password The encoded password.
     * @param fullName The full name shown in the interface.
     * @param active Whether the user can sign in.
     * @param roles The assigned roles.
     * @return The reconstituted User instance.
     */
    public static User reconstitute(Long id, String username, String password, String fullName, boolean active, Set<Role> roles) {
        var user = new User(username, password, fullName);
        user.id = id;
        user.active = active;
        user.roles = roles != null ? new HashSet<>(roles) : new HashSet<>();
        return user;
    }

    /**
     * Add a role to the user.
     *
     * @param role the role to add
     * @return the user with the added role
     */
    public User addRole(Role role) {
        this.roles.add(role);
        return this;
    }

    /**
     * Add a list of roles to the user.
     *
     * @param roles the list of roles to add
     * @return the user with the added roles
     */
    public User addRoles(List<Role> roles) {
        var validatedRoleSet = Role.validateRoleSet(roles);
        this.roles.addAll(validatedRoleSet);
        return this;
    }

    /**
     * Replace the encoded password.
     *
     * @param encodedPassword the new password, already encoded by the hashing service
     * @return the user with the new password
     */
    public User changePassword(String encodedPassword) {
        this.password = encodedPassword;
        return this;
    }

    /**
     * Let the user sign in again.
     *
     * @return the user, active
     */
    public User activate() {
        this.active = true;
        return this;
    }

    /**
     * Stop the user from signing in. Tokens already issued stop working too, because the
     * request filter checks the account on every request.
     *
     * @return the user, inactive
     */
    public User deactivate() {
        this.active = false;
        return this;
    }

    /**
     * Get every permission granted by the roles of the user.
     *
     * @return the union of the permissions of all roles
     */
    public Set<Permissions> getPermissions() {
        var permissions = EnumSet.noneOf(Permissions.class);
        roles.forEach(role -> permissions.addAll(role.getPermissions()));
        return permissions;
    }
}
