package com.cicc.platform.iam.infrastructure.persistence.jpa.entities;

import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * JPA persistence entity for the failed sign-ins of a username from one client address.
 */
@Entity
@Table(name = "login_failures",
        uniqueConstraints = @UniqueConstraint(name = "uk_login_failures_username_address",
                columnNames = {"username", "client_address"}))
@Getter
@Setter
@NoArgsConstructor
public class LoginFailurePersistenceEntity extends AuditableAbstractPersistenceEntity {

    @Column(name = "username", nullable = false, length = 150)
    private String username;

    @Column(name = "client_address", nullable = false, length = 45)
    private String clientAddress;

    @Column(name = "failures", nullable = false)
    private int failures;

    @Column(name = "last_failure_at", nullable = false)
    private Instant lastFailureAt;

    @Column(name = "locked_until")
    private Instant lockedUntil;
}
