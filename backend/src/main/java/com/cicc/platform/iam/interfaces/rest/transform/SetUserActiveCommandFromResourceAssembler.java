package com.cicc.platform.iam.interfaces.rest.transform;

import com.cicc.platform.iam.domain.model.commands.SetUserActiveCommand;
import com.cicc.platform.iam.interfaces.rest.resources.UserActivationResource;

/**
 * Assembler that translates {@link UserActivationResource} into {@link SetUserActiveCommand}.
 */
public class SetUserActiveCommandFromResourceAssembler {
    /**
     * Converts the activation request to an application command.
     *
     * @param userId the account to change
     * @param resource the activation payload
     * @param requestedBy username of the administrator
     * @return set-user-active command
     */
    public static SetUserActiveCommand toCommandFromResource(Long userId, UserActivationResource resource, String requestedBy) {
        return new SetUserActiveCommand(userId, resource == null ? null : resource.active(), requestedBy);
    }
}
