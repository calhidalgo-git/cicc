package com.cicc.platform.vault.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.vault.infrastructure.persistence.jpa.entities.SecretPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SecretPersistenceRepository extends JpaRepository<SecretPersistenceEntity, Long> {
    Optional<SecretPersistenceEntity> findByFingerprint(String fingerprint);
}
