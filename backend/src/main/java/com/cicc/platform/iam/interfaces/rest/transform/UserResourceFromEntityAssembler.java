package com.cicc.platform.iam.interfaces.rest.transform;

import com.cicc.platform.iam.domain.model.aggregates.User;
import com.cicc.platform.iam.domain.model.entities.Role;
import com.cicc.platform.iam.domain.model.valueobjects.Permissions;
import com.cicc.platform.iam.interfaces.rest.resources.UserResource;

public class UserResourceFromEntityAssembler {
    public static UserResource toResourceFromEntity(User user) {
        var roles = user.getRoles().stream().map(Role::getStringName).sorted().toList();
        var permissions = user.getPermissions().stream().map(Permissions::code).sorted().toList();
        return new UserResource(user.getId(), user.getUsername(), user.getFullName(), user.isActive(), roles, permissions);
    }
}
