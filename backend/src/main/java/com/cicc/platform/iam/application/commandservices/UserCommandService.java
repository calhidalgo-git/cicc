package com.cicc.platform.iam.application.commandservices;

import com.cicc.platform.iam.domain.model.aggregates.User;
import com.cicc.platform.iam.domain.model.commands.ChangePasswordCommand;
import com.cicc.platform.iam.domain.model.commands.CreateUserCommand;
import com.cicc.platform.iam.domain.model.commands.SeedAdministratorCommand;
import com.cicc.platform.iam.domain.model.commands.SetUserActiveCommand;
import com.cicc.platform.iam.domain.model.commands.SignInCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import org.apache.commons.lang3.tuple.ImmutablePair;

/**
 * Application service contract for IAM user commands.
 */
public interface UserCommandService {
    /**
     * Handles user sign-in.
     *
     * @param command sign-in command
     * @return authenticated user and token pair, or an UNAUTHORIZED error that never says
     *         whether the username exists, or TOO_MANY_REQUESTS while the username and client
     *         address are locked after repeated failures
     */
    Result<ImmutablePair<User, String>, ApplicationError> handle(SignInCommand command);

    /**
     * Handles the creation of a user by an administrator.
     *
     * @param command create-user command
     * @return the created user, or a conflict when the username is taken
     */
    Result<User, ApplicationError> handle(CreateUserCommand command);

    /**
     * Handles the change of the password of the signed-in user.
     *
     * @param command change-password command
     * @return the updated user, or a validation error when the current password is wrong
     */
    Result<User, ApplicationError> handle(ChangePasswordCommand command);

    /**
     * Handles the activation or deactivation of an account by an administrator.
     *
     * @param command set-user-active command
     * @return the updated user, NOT_FOUND, or a business rule violation when an administrator
     *         tries to deactivate their own account
     */
    Result<User, ApplicationError> handle(SetUserActiveCommand command);

    /**
     * Creates the first administrator when it does not exist yet. Does nothing otherwise.
     *
     * @param command seed-administrator command
     */
    void handle(SeedAdministratorCommand command);
}
