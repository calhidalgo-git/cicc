package com.cicc.platform.assessment.infrastructure.scheduling;

import com.cicc.platform.assessment.application.commandservices.AttemptCommandService;
import com.cicc.platform.assessment.domain.model.commands.CloseExpiredAttemptsCommand;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Instant;

/**
 * Closes the expired attempts every 5 minutes. It replaces the scheduled task of the operating
 * system that ran manage.py close_expired in the Django design.
 */
@Configuration
@EnableScheduling
public class ExpiredAttemptsScheduler {
    private final AttemptCommandService attemptCommandService;

    public ExpiredAttemptsScheduler(AttemptCommandService attemptCommandService) {
        this.attemptCommandService = attemptCommandService;
    }

    @Scheduled(fixedDelayString = "${cicc.attempts.close-expired-every:PT5M}", initialDelayString = "${cicc.attempts.close-expired-every:PT5M}")
    public void closeExpired() {
        attemptCommandService.handle(new CloseExpiredAttemptsCommand(Instant.now()));
    }
}
