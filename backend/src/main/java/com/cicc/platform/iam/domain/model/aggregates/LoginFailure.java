package com.cicc.platform.iam.domain.model.aggregates;

import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;

/**
 * LoginFailure aggregate root.
 * <p>
 *     Counts the failed sign-ins of a username from one client address, like django-axes did
 *     (decision D14). After {@code maxFailures} failures the pair is locked for {@code lockPeriod},
 *     even if the right password is given. Failures older than the lock period are forgotten,
 *     and a successful sign-in deletes the record.
 * </p>
 */
@Getter
public class LoginFailure extends AbstractDomainAggregateRoot<LoginFailure> {
    /** Longest username kept; longer attempts are truncated so they fit the column. */
    public static final int MAX_USERNAME_LENGTH = 150;

    /** Longest client address kept (an IPv6 address in text form). */
    public static final int MAX_ADDRESS_LENGTH = 45;

    private Long id;
    private String username;
    private String clientAddress;
    private int failures;
    private Instant lastFailureAt;
    private Instant lockedUntil;

    public LoginFailure(String username, String clientAddress) {
        this.username = normalizeUsername(username);
        this.clientAddress = normalizeAddress(clientAddress);
        this.failures = 0;
    }

    /**
     * Reconstitutes an existing record from the persistence state.
     *
     * @param id the unique identifier
     * @param username the username as typed, normalized
     * @param clientAddress the client address, normalized
     * @param failures failures counted so far
     * @param lastFailureAt moment of the last failure
     * @param lockedUntil end of the lock, or null when not locked
     * @return the reconstituted record
     */
    public static LoginFailure reconstitute(Long id, String username, String clientAddress, int failures,
                                            Instant lastFailureAt, Instant lockedUntil) {
        var loginFailure = new LoginFailure(username, clientAddress);
        loginFailure.id = id;
        loginFailure.failures = failures;
        loginFailure.lastFailureAt = lastFailureAt;
        loginFailure.lockedUntil = lockedUntil;
        return loginFailure;
    }

    /**
     * Normalizes a typed username the same way for every lookup: trimmed and truncated.
     *
     * @param username the username as typed
     * @return the username kept in the record
     */
    public static String normalizeUsername(String username) {
        var value = username == null ? "" : username.trim();
        return value.length() > MAX_USERNAME_LENGTH ? value.substring(0, MAX_USERNAME_LENGTH) : value;
    }

    /**
     * Normalizes a client address; an unknown address is kept as {@code unknown}.
     *
     * @param clientAddress the address of the client
     * @return the address kept in the record
     */
    public static String normalizeAddress(String clientAddress) {
        if (clientAddress == null || clientAddress.isBlank()) {
            return "unknown";
        }
        var value = clientAddress.trim();
        return value.length() > MAX_ADDRESS_LENGTH ? value.substring(0, MAX_ADDRESS_LENGTH) : value;
    }

    /**
     * Whether the pair is locked at the given moment.
     *
     * @param now the current moment
     * @return true while the lock has not expired
     */
    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /**
     * Records one more failed sign-in. A count whose lock has expired, or whose last failure
     * is older than the lock period, starts again from zero.
     *
     * @param now the moment of the failure
     * @param maxFailures failures that lock the pair
     * @param lockPeriod how long the lock lasts, and how long a failure is remembered
     * @return true when this failure locked the pair
     */
    public boolean registerFailure(Instant now, int maxFailures, Duration lockPeriod) {
        var lockExpired = lockedUntil != null && !now.isBefore(lockedUntil);
        var countExpired = lastFailureAt != null && now.isAfter(lastFailureAt.plus(lockPeriod));
        if (lockExpired || countExpired) {
            failures = 0;
            lockedUntil = null;
        }
        failures++;
        lastFailureAt = now;
        if (failures >= maxFailures) {
            lockedUntil = now.plus(lockPeriod);
            return true;
        }
        return false;
    }
}
