package com.cicc.platform.iam.application.internal.commandservices;

import com.cicc.platform.iam.application.commandservices.UserCommandService;
import com.cicc.platform.iam.application.internal.outboundservices.hashing.HashingService;
import com.cicc.platform.iam.application.internal.outboundservices.tokens.TokenService;
import com.cicc.platform.iam.domain.model.aggregates.LoginFailure;
import com.cicc.platform.iam.domain.model.aggregates.User;
import com.cicc.platform.iam.domain.model.commands.ChangePasswordCommand;
import com.cicc.platform.iam.domain.model.commands.CreateUserCommand;
import com.cicc.platform.iam.domain.model.commands.SeedAdministratorCommand;
import com.cicc.platform.iam.domain.model.commands.SetUserActiveCommand;
import com.cicc.platform.iam.domain.model.commands.SignInCommand;
import com.cicc.platform.iam.domain.model.entities.Role;
import com.cicc.platform.iam.domain.model.valueobjects.Roles;
import com.cicc.platform.iam.domain.repositories.LoginFailureRepository;
import com.cicc.platform.iam.domain.repositories.RoleRepository;
import com.cicc.platform.iam.domain.repositories.UserRepository;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * User command service implementation.
 */
@Service
@Slf4j
public class UserCommandServiceImpl implements UserCommandService {
    private static final String INVALID_CREDENTIALS = "Invalid username or password";

    private final UserRepository userRepository;
    private final HashingService hashingService;
    private final TokenService tokenService;
    private final RoleRepository roleRepository;
    private final LoginFailureRepository loginFailureRepository;
    private final Clock clock;
    private final int maxFailures;
    private final Duration lockPeriod;

    /**
     * Encoded password compared when the username does not exist, so a missing user takes as
     * long to answer as a wrong password and the response time does not reveal which users exist.
     */
    private final String unknownUserPasswordHash;

    public UserCommandServiceImpl(
            UserRepository userRepository,
            HashingService hashingService,
            TokenService tokenService,
            RoleRepository roleRepository,
            LoginFailureRepository loginFailureRepository,
            Clock clock,
            @Value("${cicc.login.max-failures:5}") int maxFailures,
            @Value("${cicc.login.lock-minutes:15}") long lockMinutes) {
        this.userRepository = userRepository;
        this.hashingService = hashingService;
        this.tokenService = tokenService;
        this.roleRepository = roleRepository;
        this.loginFailureRepository = loginFailureRepository;
        this.clock = clock;
        this.maxFailures = maxFailures;
        this.lockPeriod = Duration.ofMinutes(lockMinutes);
        this.unknownUserPasswordHash = hashingService.encode("cicc-unknown-user-placeholder");
    }

    @Override
    public Result<ImmutablePair<User, String>, ApplicationError> handle(SignInCommand command) {
        var now = Instant.now(clock);
        var username = LoginFailure.normalizeUsername(command.username());
        var clientAddress = LoginFailure.normalizeAddress(command.clientAddress());
        var failure = loginFailureRepository.findByUsernameAndClientAddress(username, clientAddress);
        if (failure.isPresent() && failure.get().isLockedAt(now)) {
            // Locked: not even the right password gets in until the lock expires.
            return Result.failure(ApplicationError.tooManyRequests(minutesLeft(now, failure.get().getLockedUntil())));
        }
        var user = userRepository.findByUsername(command.username());
        if (user.isEmpty()) {
            hashingService.matches(command.password(), unknownUserPasswordHash);
            return registerFailure(failure.orElseGet(() -> new LoginFailure(username, clientAddress)), now);
        }
        var passwordMatches = hashingService.matches(command.password(), user.get().getPassword());
        if (!passwordMatches || !user.get().isActive()) {
            return registerFailure(failure.orElseGet(() -> new LoginFailure(username, clientAddress)), now);
        }
        if (failure.isPresent()) {
            loginFailureRepository.deleteByUsernameAndClientAddress(username, clientAddress);
        }
        if (hashingService.upgradeEncoding(user.get().getPassword())) {
            // A password migrated from Django is saved again with BCrypt.
            userRepository.save(user.get().changePassword(hashingService.encode(command.password())));
        }
        var token = tokenService.generateToken(user.get().getUsername());
        return Result.success(ImmutablePair.of(user.get(), token));
    }

    /**
     * Counts one more failed sign-in and answers 401, or 429 when this failure locks the pair.
     */
    private Result<ImmutablePair<User, String>, ApplicationError> registerFailure(LoginFailure failure, Instant now) {
        var locked = failure.registerFailure(now, maxFailures, lockPeriod);
        loginFailureRepository.save(failure);
        if (locked) {
            log.warn("Sign-in locked for {} minutes after {} failures", lockPeriod.toMinutes(), maxFailures);
            return Result.failure(ApplicationError.tooManyRequests(lockPeriod.toMinutes()));
        }
        return Result.failure(ApplicationError.unauthorized(INVALID_CREDENTIALS));
    }

    /**
     * Whole minutes until the lock ends, rounded up, and at least one.
     */
    private static long minutesLeft(Instant now, Instant lockedUntil) {
        var seconds = Duration.between(now, lockedUntil).toSeconds();
        return Math.max(1, (seconds + 59) / 60);
    }

    @Override
    public Result<User, ApplicationError> handle(CreateUserCommand command) {
        if (userRepository.existsByUsername(command.username())) {
            return Result.failure(ApplicationError.conflict("User", "Username '%s' already exists".formatted(command.username())));
        }
        var requestedRoles = Role.validateRoleSet(command.roles());
        var roles = requestedRoles.stream()
                .map(role -> roleRepository.findByName(role.getName()))
                .toList();
        if (roles.stream().anyMatch(Optional::isEmpty)) {
            return Result.failure(ApplicationError.notFound("Role", "one or more role names"));
        }
        var resolvedRoles = roles.stream().map(Optional::get).toList();
        var user = new User(command.username(), hashingService.encode(command.password()), command.fullName(), resolvedRoles);
        try {
            return Result.success(userRepository.save(user));
        } catch (RuntimeException e) {
            log.error("Could not create user {}: {}", command.username(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("create-user", "The user could not be saved"));
        }
    }

    @Override
    public Result<User, ApplicationError> handle(ChangePasswordCommand command) {
        var user = userRepository.findByUsername(command.username());
        if (user.isEmpty()) {
            return Result.failure(ApplicationError.notFound("User", command.username()));
        }
        if (!hashingService.matches(command.currentPassword(), user.get().getPassword())) {
            return Result.failure(ApplicationError.validationError("currentPassword", "The current password is not correct"));
        }
        user.get().changePassword(hashingService.encode(command.newPassword()));
        try {
            return Result.success(userRepository.save(user.get()));
        } catch (RuntimeException e) {
            log.error("Could not change the password of {}: {}", command.username(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("change-password", "The password could not be saved"));
        }
    }

    @Override
    public Result<User, ApplicationError> handle(SetUserActiveCommand command) {
        var user = userRepository.findById(command.userId());
        if (user.isEmpty()) {
            return Result.failure(ApplicationError.notFound("User", command.userId().toString()));
        }
        if (!command.active() && user.get().getUsername().equals(command.requestedBy())) {
            return Result.failure(ApplicationError.businessRuleViolation(
                    "self-deactivation", "An administrator cannot deactivate their own account"));
        }
        if (command.active()) {
            user.get().activate();
        } else {
            user.get().deactivate();
        }
        try {
            var saved = userRepository.save(user.get());
            if (command.active()) {
                // Reactivating also lifts any sign-in lock of the account.
                loginFailureRepository.deleteByUsername(LoginFailure.normalizeUsername(saved.getUsername()));
            }
            return Result.success(saved);
        } catch (RuntimeException e) {
            log.error("Could not change the state of user {}: {}", command.userId(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("set-user-active", "The user could not be saved"));
        }
    }

    @Override
    public void handle(SeedAdministratorCommand command) {
        if (userRepository.existsByUsername(command.username())) {
            return;
        }
        var adminRole = roleRepository.findByName(Roles.ROLE_ADMIN)
                .orElseThrow(() -> new IllegalStateException("Role ROLE_ADMIN is missing: roles must be seeded first"));
        var administrator = new User(command.username(), hashingService.encode(command.password()), "Administrador", List.of(adminRole));
        userRepository.save(administrator);
        log.info("Administrator {} created", command.username());
    }
}
