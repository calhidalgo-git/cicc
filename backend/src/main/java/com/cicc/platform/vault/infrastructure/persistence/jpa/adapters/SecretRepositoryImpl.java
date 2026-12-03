package com.cicc.platform.vault.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.vault.domain.model.aggregates.Secret;
import com.cicc.platform.vault.domain.repositories.SecretRepository;
import com.cicc.platform.vault.infrastructure.persistence.jpa.entities.SecretPersistenceEntity;
import com.cicc.platform.vault.infrastructure.persistence.jpa.repositories.SecretPersistenceRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class SecretRepositoryImpl implements SecretRepository {
    private final SecretPersistenceRepository repository;

    public SecretRepositoryImpl(SecretPersistenceRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Secret> findById(Long id) {
        return repository.findById(id).map(SecretRepositoryImpl::toDomain);
    }

    @Override
    public Optional<Secret> findByFingerprint(String fingerprint) {
        return repository.findByFingerprint(fingerprint).map(SecretRepositoryImpl::toDomain);
    }

    @Override
    public Secret save(Secret secret) {
        var entity = new SecretPersistenceEntity();
        if (secret.getId() != null) {
            entity.setId(secret.getId());
        }
        entity.setFingerprint(secret.getFingerprint());
        entity.setCiphertext(secret.getCiphertext());
        entity.setContext(secret.getContext());
        return toDomain(repository.save(entity));
    }

    private static Secret toDomain(SecretPersistenceEntity entity) {
        return Secret.reconstitute(entity.getId(), entity.getFingerprint(), entity.getCiphertext(), entity.getContext(), entity.getCreatedAt());
    }
}
