package com.cicc.platform.iam.infrastructure.persistence.jpa.assemblers;

import com.cicc.platform.iam.domain.model.aggregates.LoginFailure;
import com.cicc.platform.iam.infrastructure.persistence.jpa.entities.LoginFailurePersistenceEntity;

/**
 * Static assembler between the LoginFailure domain and persistence representations.
 */
public final class LoginFailurePersistenceAssembler {

    private LoginFailurePersistenceAssembler() {
    }

    public static LoginFailure toDomainFromPersistence(LoginFailurePersistenceEntity entity) {
        if (entity == null) {
            return null;
        }
        return LoginFailure.reconstitute(
                entity.getId(),
                entity.getUsername(),
                entity.getClientAddress(),
                entity.getFailures(),
                entity.getLastFailureAt(),
                entity.getLockedUntil());
    }

    /**
     * Copies the domain state into a persistence entity.
     *
     * @param loginFailure the domain record
     * @param entity the managed entity to update, or null to create a new one
     * @return the entity to save
     */
    public static LoginFailurePersistenceEntity toPersistenceFromDomain(LoginFailure loginFailure,
                                                                        LoginFailurePersistenceEntity entity) {
        var target = entity == null ? new LoginFailurePersistenceEntity() : entity;
        target.setUsername(loginFailure.getUsername());
        target.setClientAddress(loginFailure.getClientAddress());
        target.setFailures(loginFailure.getFailures());
        target.setLastFailureAt(loginFailure.getLastFailureAt());
        target.setLockedUntil(loginFailure.getLockedUntil());
        return target;
    }
}
