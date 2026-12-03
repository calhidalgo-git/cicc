package com.cicc.platform.vault.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.vault.domain.model.aggregates.PrivateAsset;
import com.cicc.platform.vault.domain.repositories.PrivateAssetRepository;
import com.cicc.platform.vault.infrastructure.persistence.jpa.entities.PrivateAssetPersistenceEntity;
import com.cicc.platform.vault.infrastructure.persistence.jpa.repositories.PrivateAssetPersistenceRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class PrivateAssetRepositoryImpl implements PrivateAssetRepository {
    private final PrivateAssetPersistenceRepository repository;

    public PrivateAssetRepositoryImpl(PrivateAssetPersistenceRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<PrivateAsset> findByKey(String key) {
        return repository.findByKey(key).map(PrivateAssetRepositoryImpl::toDomain);
    }

    @Override
    public PrivateAsset save(PrivateAsset asset) {
        var entity = new PrivateAssetPersistenceEntity();
        if (asset.getId() != null) {
            entity.setId(asset.getId());
        }
        entity.setKey(asset.getKey());
        entity.setContentType(asset.getContentType());
        entity.setFilePath(asset.getFilePath());
        entity.setSize(asset.getSize());
        return toDomain(repository.save(entity));
    }

    private static PrivateAsset toDomain(PrivateAssetPersistenceEntity entity) {
        return PrivateAsset.reconstitute(entity.getId(), entity.getKey(), entity.getContentType(), entity.getFilePath(), entity.getSize());
    }
}
