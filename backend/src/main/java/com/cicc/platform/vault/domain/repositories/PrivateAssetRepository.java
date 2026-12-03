package com.cicc.platform.vault.domain.repositories;

import com.cicc.platform.vault.domain.model.aggregates.PrivateAsset;

import java.util.Optional;

public interface PrivateAssetRepository {
    Optional<PrivateAsset> findByKey(String key);

    PrivateAsset save(PrivateAsset asset);
}
