package com.cicc.platform.iam.interfaces.rest.transform;

import com.cicc.platform.iam.domain.model.commands.SignInCommand;
import com.cicc.platform.iam.interfaces.rest.resources.SignInResource;

/**
 * Assembler that translates {@link SignInResource} into {@link SignInCommand}.
 */
public class SignInCommandFromResourceAssembler {
    /**
     * Converts the incoming sign-in resource to an application command.
     *
     * @param signInResource sign-in payload from REST API
     * @param clientAddress address of the client that sends the request
     * @return sign-in command consumed by the application layer
     */
    public static SignInCommand toCommandFromResource(SignInResource signInResource, String clientAddress) {
        return new SignInCommand(signInResource.username(), signInResource.password(), clientAddress);
    }
}
