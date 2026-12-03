package com.cicc.platform.library.application.queryservices;

import com.cicc.platform.library.domain.model.aggregates.Resource;
import com.cicc.platform.library.domain.model.aggregates.ResourceVersion;
import com.cicc.platform.library.domain.model.queries.GetResourceByIdQuery;
import com.cicc.platform.library.domain.model.queries.GetResourceVersionByIdQuery;
import com.cicc.platform.library.domain.model.queries.GetResourcesQuery;
import com.cicc.platform.library.domain.model.queries.GetVersionsByResourceIdQuery;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ResourceQueryService {
    List<Resource> handle(GetResourcesQuery query);

    Optional<Resource> handle(GetResourceByIdQuery query);

    List<ResourceVersion> handle(GetVersionsByResourceIdQuery query);

    Optional<ResourceVersion> handle(GetResourceVersionByIdQuery query);

    /**
     * Number of versions of each resource.
     */
    Map<Long, Long> countVersions(List<Long> resourceIds);
}
