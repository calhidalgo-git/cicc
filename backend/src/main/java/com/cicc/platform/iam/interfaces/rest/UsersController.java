package com.cicc.platform.iam.interfaces.rest;

import com.cicc.platform.audit.interfaces.acl.AuditContextFacade;
import com.cicc.platform.iam.application.commandservices.UserCommandService;
import com.cicc.platform.iam.application.queryservices.UserQueryService;
import com.cicc.platform.iam.domain.model.aggregates.User;
import com.cicc.platform.iam.domain.model.queries.GetAllUsersQuery;
import com.cicc.platform.iam.domain.model.queries.GetUserByIdQuery;
import com.cicc.platform.iam.domain.model.queries.GetUserByUsernameQuery;
import com.cicc.platform.iam.interfaces.rest.resources.ChangePasswordResource;
import com.cicc.platform.iam.interfaces.rest.resources.CreateUserResource;
import com.cicc.platform.iam.interfaces.rest.resources.UserActivationResource;
import com.cicc.platform.iam.interfaces.rest.resources.UserResource;
import com.cicc.platform.iam.interfaces.rest.transform.ChangePasswordCommandFromResourceAssembler;
import com.cicc.platform.iam.interfaces.rest.transform.CreateUserCommandFromResourceAssembler;
import com.cicc.platform.iam.interfaces.rest.transform.SetUserActiveCommandFromResourceAssembler;
import com.cicc.platform.iam.interfaces.rest.transform.UserResourceFromEntityAssembler;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import com.cicc.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
import com.cicc.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Users controller.
 * <p>
 *     Accounts are managed by users with the {@code manage_users} permission (administrators).
 *     Any signed-in user can read their own profile and change their own password.
 * </p>
 */
@RestController
@RequestMapping(value = "/api/v1/users", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Users", description = "User management endpoints")
public class UsersController {
    private final UserQueryService userQueryService;
    private final UserCommandService userCommandService;
    private final AuditContextFacade auditContextFacade;

    public UsersController(UserQueryService userQueryService, UserCommandService userCommandService,
                           AuditContextFacade auditContextFacade) {
        this.userQueryService = userQueryService;
        this.userCommandService = userCommandService;
        this.auditContextFacade = auditContextFacade;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('manage_users')")
    @Operation(
        summary = "Create user",
        description = "Creates the account of a person with the given roles. Requires the manage_users permission.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(
                responseCode = "201",
                description = "User created successfully",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResource.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid input data or unknown role name"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
            @ApiResponse(responseCode = "403", description = "Forbidden - manage_users permission required"),
            @ApiResponse(responseCode = "409", description = "Conflict - username already taken")
    })
    public ResponseEntity<?> createUser(
            @RequestBody CreateUserResource createUserResource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        var createUserCommand = CreateUserCommandFromResourceAssembler.toCommandFromResource(createUserResource);
        var result = userCommandService.handle(createUserCommand);
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                UserResourceFromEntityAssembler::toResourceFromEntity,
                HttpStatus.CREATED
        );
    }

    @GetMapping
    @PreAuthorize("hasAuthority('manage_users')")
    @Operation(
        summary = "Get all users",
        description = "Retrieves every user with their roles and permissions. Requires the manage_users permission.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(
                responseCode = "200",
                description = "Users retrieved successfully",
                content = @Content(schema = @Schema(implementation = UserResource.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
            @ApiResponse(responseCode = "403", description = "Forbidden - manage_users permission required")
    })
    public ResponseEntity<List<UserResource>> getAllUsers(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        var getAllUsersQuery = new GetAllUsersQuery();
        var users = userQueryService.handle(getAllUsersQuery);
        var userResources = users.stream().map(UserResourceFromEntityAssembler::toResourceFromEntity).toList();
        return ResponseEntity.ok(userResources);
    }

    @GetMapping(value = "/me")
    @Operation(
        summary = "Get the signed-in user",
        description = "Retrieves the profile, roles and permissions of the user that owns the token. The frontend uses it to build the menu.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(
                responseCode = "200",
                description = "User retrieved successfully",
                content = @Content(schema = @Schema(implementation = UserResource.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid")
    })
    public ResponseEntity<?> getCurrentUser(
            Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        var user = userQueryService.handle(new GetUserByUsernameQuery(authentication.getName()));
        if (user.isEmpty()) {
            return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                    ApplicationError.notFound("User", authentication.getName()));
        }
        return ResponseEntity.ok(UserResourceFromEntityAssembler.toResourceFromEntity(user.get()));
    }

    @PutMapping(value = "/me/password", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
        summary = "Change the password of the signed-in user",
        description = "Replaces the password after checking the current one.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Password changed"),
            @ApiResponse(responseCode = "400", description = "Current password is wrong or the new one breaks the password policy"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid")
    })
    public ResponseEntity<?> changePassword(
            Authentication authentication,
            @RequestBody ChangePasswordResource changePasswordResource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        var changePasswordCommand = ChangePasswordCommandFromResourceAssembler.toCommandFromResource(
                authentication.getName(), changePasswordResource);
        var result = userCommandService.handle(changePasswordCommand);
        return switch (result) {
            case Result.Success<?, ApplicationError> _ -> {
                auditContextFacade.record(authentication.getName(), "Cambio de contraseña");
                yield ResponseEntity.noContent().build();
            }
            case Result.Failure<?, ApplicationError> failure ->
                    ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(failure.error());
        };
    }

    @PutMapping(value = "/{userId}/activation", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('manage_users')")
    @Operation(
        summary = "Activate or deactivate a user",
        description = "An inactive user cannot sign in, and the tokens already issued stop working. "
                + "Reactivating also lifts a sign-in lock. Accounts are never deleted. Requires the manage_users permission.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(
                responseCode = "200",
                description = "User updated",
                content = @Content(schema = @Schema(implementation = UserResource.class))
            ),
            @ApiResponse(responseCode = "400", description = "active is missing"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
            @ApiResponse(responseCode = "403", description = "Forbidden - manage_users permission required"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "An administrator cannot deactivate their own account")
    })
    public ResponseEntity<?> setUserActive(
            Authentication authentication,
            @PathVariable
            @Parameter(description = "Unique user identifier", example = "2", required = true)
            Long userId,
            @RequestBody UserActivationResource userActivationResource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        var command = SetUserActiveCommandFromResourceAssembler.toCommandFromResource(
                userId, userActivationResource, authentication.getName());
        var result = userCommandService.handle(command);
        if (result instanceof Result.Success<User, ApplicationError> success) {
            var action = success.value().isActive() ? "Activa cuenta %s" : "Desactiva cuenta %s";
            auditContextFacade.record(authentication.getName(), action.formatted(success.value().getUsername()));
        }
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                UserResourceFromEntityAssembler::toResourceFromEntity,
                HttpStatus.OK
        );
    }

    @GetMapping(value = "/{userId}")
    @PreAuthorize("hasAuthority('manage_users')")
    @Operation(
        summary = "Get user by ID",
        description = "Retrieves a specific user by unique identifier. Requires the manage_users permission.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(
                responseCode = "200",
                description = "User retrieved successfully",
                content = @Content(schema = @Schema(implementation = UserResource.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - JWT token required or invalid"),
            @ApiResponse(responseCode = "403", description = "Forbidden - manage_users permission required"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<?> getUserById(
            @PathVariable
            @Parameter(description = "Unique user identifier", example = "1", required = true)
            Long userId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        var getUserByIdQuery = new GetUserByIdQuery(userId);
        var user = userQueryService.handle(getUserByIdQuery);
        if (user.isEmpty()) {
            return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                    ApplicationError.notFound("User", userId.toString()));
        }
        return ResponseEntity.ok(UserResourceFromEntityAssembler.toResourceFromEntity(user.get()));
    }
}
