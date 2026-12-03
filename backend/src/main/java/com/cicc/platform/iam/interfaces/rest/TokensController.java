package com.cicc.platform.iam.interfaces.rest;

import com.cicc.platform.audit.interfaces.acl.AuditContextFacade;
import com.cicc.platform.iam.application.commandservices.UserCommandService;
import com.cicc.platform.iam.domain.model.aggregates.LoginFailure;
import com.cicc.platform.iam.domain.model.aggregates.User;
import com.cicc.platform.iam.interfaces.rest.resources.AuthenticatedUserResource;
import com.cicc.platform.iam.interfaces.rest.resources.SignInResource;
import com.cicc.platform.iam.interfaces.rest.transform.AuthenticatedUserResourceFromEntityAssembler;
import com.cicc.platform.iam.interfaces.rest.transform.SignInCommandFromResourceAssembler;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import com.cicc.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller that handles authentication and security token generation.
 */
@RestController
@RequestMapping(value = "/api/v1/tokens", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Tokens", description = "Authentication and security token management endpoints")
public class TokensController {
    private final UserCommandService userCommandService;
    private final AuditContextFacade auditContextFacade;

    public TokensController(UserCommandService userCommandService, AuditContextFacade auditContextFacade) {
        this.userCommandService = userCommandService;
        this.auditContextFacade = auditContextFacade;
    }

    @PostMapping
    @Operation(
        summary = "Create authentication token (Sign-in)",
        description = "Authenticates a user with provided credentials and returns a JWT token for subsequent requests."
    )
    @ApiResponses(value = {
            @ApiResponse(
                responseCode = "200",
                description = "Token generated successfully",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthenticatedUserResource.class))
            ),
            @ApiResponse(responseCode = "400", description = "Username or password missing"),
            @ApiResponse(responseCode = "401", description = "Wrong username or password, or inactive user"),
            @ApiResponse(responseCode = "429", description = "Too many failed sign-ins for this username from this address; details has the minutes left")
    })
    public ResponseEntity<?> generateToken(
            @RequestBody SignInResource signInResource,
            HttpServletRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        // Behind a proxy, getRemoteAddr() is the client address only when
        // server.forward-headers-strategy is set (the prod profile does it).
        var signInCommand = SignInCommandFromResourceAssembler.toCommandFromResource(signInResource, request.getRemoteAddr());
        var result = userCommandService.handle(signInCommand);
        switch (result) {
            case Result.Success<ImmutablePair<User, String>, ApplicationError> success ->
                    auditContextFacade.record(success.value().getLeft().getUsername(), "Inicio de sesión");
            case Result.Failure<ImmutablePair<User, String>, ApplicationError> failure -> {
                // Only the typed username, truncated; never the password.
                var typed = StringUtils.abbreviate(LoginFailure.normalizeUsername(signInCommand.username()), 50);
                var action = "TOO_MANY_REQUESTS".equals(failure.error().code())
                        ? "Inicio de sesión bloqueado: %s"
                        : "Intento fallido de inicio de sesión: %s";
                auditContextFacade.record(null, action.formatted(typed));
            }
        }
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                auth -> AuthenticatedUserResourceFromEntityAssembler.toResourceFromEntity(auth.getLeft(), auth.getRight()),
                HttpStatus.OK
        );
    }
}
