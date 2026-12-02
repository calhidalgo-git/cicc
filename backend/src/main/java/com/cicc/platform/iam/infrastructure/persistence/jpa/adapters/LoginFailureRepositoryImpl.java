package com.cicc.platform.iam.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.iam.domain.model.aggregates.LoginFailure;
import com.cicc.platform.iam.domain.repositories.LoginFailureRepository;
import com.cicc.platform.iam.infrastructure.persistence.jpa.assemblers.LoginFailurePersistenceAssembler;
import com.cicc.platform.iam.infrastructure.persistence.jpa.repositories.LoginFailurePersistenceRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository adapter of the failed sign-ins over Spring Data JPA.
 */
@Repository
public class LoginFailureRepositoryImpl implements LoginFailureRepository {

    private final LoginFailurePersistenceRepository loginFailurePersistenceRepository;

    public LoginFailureRepositoryImpl(LoginFailurePersistenceRepository loginFailurePersistenceRepository) {
        this.loginFailurePersistenceRepository = loginFailurePersistenceRepository;
    }

    @Override
    public Optional<LoginFailure> findByUsernameAndClientAddress(String username, String clientAddress) {
        return loginFailurePersistenceRepository.findByUsernameAndClientAddress(username, clientAddress)
                .map(LoginFailurePersistenceAssembler::toDomainFromPersistence);
    }

    @Override
    public LoginFailure save(LoginFailure loginFailure) {
        var current = loginFailure.getId() == null
                ? null
                : loginFailurePersistenceRepository.findById(loginFailure.getId()).orElse(null);
        var saved = loginFailurePersistenceRepository.save(
                LoginFailurePersistenceAssembler.toPersistenceFromDomain(loginFailure, current));
        return LoginFailurePersistenceAssembler.toDomainFromPersistence(saved);
    }

    @Override
    public void deleteByUsernameAndClientAddress(String username, String clientAddress) {
        loginFailurePersistenceRepository.deleteByUsernameAndClientAddress(username, clientAddress);
    }

    @Override
    public void deleteByUsername(String username) {
        loginFailurePersistenceRepository.deleteByUsername(username);
    }
}
