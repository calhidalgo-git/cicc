package com.cicc.platform.iam.interfaces.rest.transform;

import com.cicc.platform.iam.domain.model.commands.CreateUserCommand;
import com.cicc.platform.iam.domain.model.entities.Role;
import com.cicc.platform.iam.interfaces.rest.resources.CreateUserResource;

import java.util.ArrayList;

public class CreateUserCommandFromResourceAssembler {
    public static CreateUserCommand toCommandFromResource(CreateUserResource resource) {
        var roles = resource.roles() != null
                ? resource.roles().stream().map(Role::toRoleFromName).toList()
                : new ArrayList<Role>();
        return new CreateUserCommand(resource.username(), resource.password(), resource.fullName(), roles);
    }
}
