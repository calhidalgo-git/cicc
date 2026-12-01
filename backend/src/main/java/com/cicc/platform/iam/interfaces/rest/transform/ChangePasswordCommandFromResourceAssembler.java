package com.cicc.platform.iam.interfaces.rest.transform;

import com.cicc.platform.iam.domain.model.commands.ChangePasswordCommand;
import com.cicc.platform.iam.interfaces.rest.resources.ChangePasswordResource;

public class ChangePasswordCommandFromResourceAssembler {
    public static ChangePasswordCommand toCommandFromResource(String username, ChangePasswordResource resource) {
        return new ChangePasswordCommand(username, resource.currentPassword(), resource.newPassword());
    }
}
