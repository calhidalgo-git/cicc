package com.cicc.platform.library.domain.repositories;

import com.cicc.platform.library.domain.model.aggregates.ResourceVersion;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ResourceVersionRepository {
    Optional<ResourceVersion> findById(Long id);

    List<ResourceVersion> findByResourceId(Long resourceId);

    boolean existsByResourceIdAndNumber(Long resourceId, int number);

    int findMaxNumberByResourceId(Long resourceId);

    /**
     * Number of versions of each resource, in one query.
     */
    Map<Long, Long> countByResourceIds(List<Long> resourceIds);

    ResourceVersion save(ResourceVersion version);
}
