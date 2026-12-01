package com.cicc.platform.iam.interfaces.rest.transform;

import com.cicc.platform.iam.domain.model.aggregates.User;
import com.cicc.platform.iam.domain.model.entities.Role;
import com.cicc.platform.iam.domain.model.valueobjects.Permissions;
import com.cicc.platform.iam.interfaces.rest.resources.AuthenticatedUserResource;

public class AuthenticatedUserResourceFromEntityAssembler {
    public static AuthenticatedUserResource toResourceFromEntity(User user, String token) {
        var roles = user.getRoles().stream().map(Role::getStringName).sorted().toList();
        var permissions = user.getPermissions().stream().map(Permissions::code).sorted().toList();
        return new AuthenticatedUserResource(user.getId(), user.getUsername(), user.getFullName(), roles, permissions, token);
    }
}
