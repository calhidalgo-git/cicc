package com.cicc.platform.vault.domain.repositories;

import com.cicc.platform.vault.domain.model.aggregates.Secret;

import java.util.Optional;

public interface SecretRepository {
    Optional<Secret> findById(Long id);

    Optional<Secret> findByFingerprint(String fingerprint);

    Secret save(Secret secret);
}
