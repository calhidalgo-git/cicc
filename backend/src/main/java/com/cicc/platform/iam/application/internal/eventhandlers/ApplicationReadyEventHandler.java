package com.cicc.platform.iam.application.internal.eventhandlers;

import com.cicc.platform.iam.application.commandservices.RoleCommandService;
import com.cicc.platform.iam.application.commandservices.UserCommandService;
import com.cicc.platform.iam.domain.model.commands.SeedAdministratorCommand;
import org.springframework.beans.factory.annotation.Value;
import com.cicc.platform.iam.domain.model.commands.SeedRolesCommand;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;

/**
 * Application lifecycle handler that ensures IAM roles are seeded when the application is ready.
 */
@Service
@Slf4j
public class ApplicationReadyEventHandler {
    private final RoleCommandService roleCommandService;
    private final UserCommandService userCommandService;
    private final String administratorUsername;
    private final String administratorPassword;

    public ApplicationReadyEventHandler(
            RoleCommandService roleCommandService,
            UserCommandService userCommandService,
            @Value("${cicc.bootstrap.admin.username:}") String administratorUsername,
            @Value("${cicc.bootstrap.admin.password:}") String administratorPassword) {
        this.roleCommandService = roleCommandService;
        this.userCommandService = userCommandService;
        this.administratorUsername = administratorUsername;
        this.administratorPassword = administratorPassword;
    }

    /**
     * Handles the Spring application-ready event and triggers role seeding verification.
     *
     * @param event Spring Boot readiness event
     */
    @EventListener
    public void on(ApplicationReadyEvent event) {
        var applicationName = event.getApplicationContext().getId();
        log.info("Starting to verify if roles seeding is needed for {} at {}", applicationName, currentTimestamp());
        var seedRolesCommand = new SeedRolesCommand();
        roleCommandService.handle(seedRolesCommand);
        log.info("Roles seeding verification finished for {} at {}", applicationName, currentTimestamp());
        if (administratorUsername.isBlank() || administratorPassword.isBlank()) {
            log.info("CICC_ADMIN_USERNAME and CICC_ADMIN_PASSWORD are not set: no administrator is seeded");
            return;
        }
        userCommandService.handle(new SeedAdministratorCommand(administratorUsername, administratorPassword));
    }

    private Timestamp currentTimestamp() {
        return new Timestamp(System.currentTimeMillis());
    }
}
