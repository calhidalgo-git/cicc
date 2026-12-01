package com.cicc.platform.iam.interfaces.acl;

import com.cicc.platform.iam.application.commandservices.UserCommandService;
import com.cicc.platform.iam.application.queryservices.UserQueryService;
import com.cicc.platform.iam.domain.model.commands.CreateUserCommand;
import com.cicc.platform.iam.domain.model.entities.Role;
import com.cicc.platform.iam.domain.model.queries.GetUserByIdQuery;
import com.cicc.platform.iam.domain.model.queries.GetUserByUsernameQuery;
import com.cicc.platform.shared.application.result.Result;
import org.apache.logging.log4j.util.Strings;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * IAM context facade.
 * <p>
 *     The other bounded contexts (learning, assessment, audit, ...) use it to resolve users
 *     without touching the iam domain.
 * </p>
 */
@Service
public class IamContextFacade {
    private final UserCommandService userCommandService;
    private final UserQueryService userQueryService;

    public IamContextFacade(UserCommandService userCommandService, UserQueryService userQueryService) {
        this.userCommandService = userCommandService;
        this.userQueryService = userQueryService;
    }

    /**
     * Creates a user with the given roles.
     *
     * @param username the username
     * @param password the raw password
     * @param fullName the full name
     * @param roleNames the role names; a participant when empty
     * @return the id of the new user, or 0 when it could not be created
     */
    public Long createUser(String username, String password, String fullName, List<String> roleNames) {
        var roles = roleNames != null ? roleNames.stream().map(Role::toRoleFromName).toList() : new ArrayList<Role>();
        var createUserCommand = new CreateUserCommand(username, password, fullName, roles);
        var result = userCommandService.handle(createUserCommand);
        if (result instanceof Result.Success(var user)) {
            return user.getId();
        }
        return 0L;
    }

    /**
     * Fetches the id of a user.
     *
     * @param username the username
     * @return the id, or 0 when the user does not exist
     */
    public Long fetchUserIdByUsername(String username) {
        var getUserByUsernameQuery = new GetUserByUsernameQuery(username);
        var result = userQueryService.handle(getUserByUsernameQuery);
        if (result.isEmpty()) return 0L;
        return result.get().getId();
    }

    /**
     * Fetches the username of a user.
     *
     * @param userId the id of the user
     * @return the username, or an empty string when the user does not exist
     */
    public String fetchUsernameByUserId(Long userId) {
        var getUserByIdQuery = new GetUserByIdQuery(userId);
        var result = userQueryService.handle(getUserByIdQuery);
        if (result.isEmpty()) return Strings.EMPTY;
        return result.get().getUsername();
    }
}
