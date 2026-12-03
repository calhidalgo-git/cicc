package com.cicc.platform.library.domain.repositories;

import com.cicc.platform.library.domain.model.aggregates.Resource;

import java.util.List;
import java.util.Optional;

public interface ResourceRepository {
    Optional<Resource> findById(Long id);

    /**
     * Resources matching the filters, ordered by id. {@code text}, {@code area} and {@code kind}
     * are ignored when null.
     */
    List<Resource> search(String text, String area, String kind, boolean includeUnpublished);

    Resource save(Resource resource);
}
