package com.cicc.platform.iam.domain.repositories;

import com.cicc.platform.iam.domain.model.aggregates.LoginFailure;

import java.util.Optional;

/**
 * Repository port of the failed sign-ins of each username and client address.
 */
public interface LoginFailureRepository {
    Optional<LoginFailure> findByUsernameAndClientAddress(String username, String clientAddress);

    LoginFailure save(LoginFailure loginFailure);

    void deleteByUsernameAndClientAddress(String username, String clientAddress);

    /**
     * Removes every record of a username, from any address. Used when an administrator
     * reactivates the account, so the person is not left locked.
     *
     * @param username the username
     */
    void deleteByUsername(String username);
}
