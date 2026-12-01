package com.cicc.platform.iam.interfaces.rest.transform;

import com.cicc.platform.iam.domain.model.entities.Role;
import com.cicc.platform.iam.domain.model.valueobjects.Permissions;
import com.cicc.platform.iam.interfaces.rest.resources.RoleResource;

public class RoleResourceFromEntityAssembler {
    public static RoleResource toResourceFromEntity(Role role) {
        var permissions = role.getPermissions().stream().map(Permissions::code).sorted().toList();
        return new RoleResource(role.getId(), role.getStringName(), permissions);
    }
}
