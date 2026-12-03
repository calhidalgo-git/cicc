package com.cicc.platform.vault.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.vault.infrastructure.persistence.jpa.entities.PrivateAssetPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PrivateAssetPersistenceRepository extends JpaRepository<PrivateAssetPersistenceEntity, Long> {
    Optional<PrivateAssetPersistenceEntity> findByKey(String key);
}
