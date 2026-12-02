package com.cicc.platform.iam.domain;

import com.cicc.platform.iam.domain.model.aggregates.LoginFailure;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Rules of the sign-in lock (replacement of django-axes, D14): 5 failures lock 15 minutes.
 */
class LoginFailureTest {
    private static final Duration LOCK = Duration.ofMinutes(15);
    private static final Instant START = Instant.parse("2026-12-02T10:00:00Z");

    @Test
    void fifthFailureLocksForFifteenMinutes() {
        var failure = new LoginFailure("ana", "10.0.0.1");
        for (int i = 1; i <= 4; i++) {
            assertThat(failure.registerFailure(START.plusSeconds(i), 5, LOCK)).isFalse();
        }
        assertThat(failure.isLockedAt(START.plusSeconds(4))).isFalse();
        assertThat(failure.registerFailure(START.plusSeconds(5), 5, LOCK)).isTrue();
        assertThat(failure.getLockedUntil()).isEqualTo(START.plusSeconds(5).plus(LOCK));
        assertThat(failure.isLockedAt(START.plusSeconds(5).plus(LOCK).minusSeconds(1))).isTrue();
        assertThat(failure.isLockedAt(START.plusSeconds(5).plus(LOCK))).isFalse();
    }

    @Test
    void failureAfterAnExpiredLockStartsAgainFromOne() {
        var failure = new LoginFailure("ana", "10.0.0.1");
        for (int i = 1; i <= 5; i++) {
            failure.registerFailure(START, 5, LOCK);
        }
        assertThat(failure.registerFailure(START.plus(LOCK), 5, LOCK)).isFalse();
        assertThat(failure.getFailures()).isEqualTo(1);
        assertThat(failure.getLockedUntil()).isNull();
    }

    @Test
    void oldFailuresAreForgotten() {
        var failure = new LoginFailure("ana", "10.0.0.1");
        for (int i = 1; i <= 4; i++) {
            failure.registerFailure(START, 5, LOCK);
        }
        assertThat(failure.registerFailure(START.plus(LOCK).plusSeconds(1), 5, LOCK)).isFalse();
        assertThat(failure.getFailures()).isEqualTo(1);
    }

    @Test
    void usernameAndAddressAreNormalized() {
        var failure = new LoginFailure("  " + "x".repeat(200) + "  ", "  ");
        assertThat(failure.getUsername()).hasSize(LoginFailure.MAX_USERNAME_LENGTH);
        assertThat(failure.getClientAddress()).isEqualTo("unknown");
    }
}
