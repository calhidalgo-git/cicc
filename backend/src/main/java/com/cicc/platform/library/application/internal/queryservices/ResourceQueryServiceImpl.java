package com.cicc.platform.library.application.internal.queryservices;

import com.cicc.platform.library.application.queryservices.ResourceQueryService;
import com.cicc.platform.library.domain.model.aggregates.Resource;
import com.cicc.platform.library.domain.model.aggregates.ResourceVersion;
import com.cicc.platform.library.domain.model.queries.GetResourceByIdQuery;
import com.cicc.platform.library.domain.model.queries.GetResourceVersionByIdQuery;
import com.cicc.platform.library.domain.model.queries.GetResourcesQuery;
import com.cicc.platform.library.domain.model.queries.GetVersionsByResourceIdQuery;
import com.cicc.platform.library.domain.repositories.ResourceRepository;
import com.cicc.platform.library.domain.repositories.ResourceVersionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ResourceQueryServiceImpl implements ResourceQueryService {
    private final ResourceRepository resourceRepository;
    private final ResourceVersionRepository resourceVersionRepository;

    public ResourceQueryServiceImpl(ResourceRepository resourceRepository, ResourceVersionRepository resourceVersionRepository) {
        this.resourceRepository = resourceRepository;
        this.resourceVersionRepository = resourceVersionRepository;
    }

    @Override
    public List<Resource> handle(GetResourcesQuery query) {
        return resourceRepository.search(blankToNull(query.text()), blankToNull(query.area()), blankToNull(query.kind()),
                query.includeUnpublished());
    }

    @Override
    public Optional<Resource> handle(GetResourceByIdQuery query) {
        return resourceRepository.findById(query.resourceId());
    }

    @Override
    public List<ResourceVersion> handle(GetVersionsByResourceIdQuery query) {
        return resourceVersionRepository.findByResourceId(query.resourceId());
    }

    @Override
    public Optional<ResourceVersion> handle(GetResourceVersionByIdQuery query) {
        return resourceVersionRepository.findById(query.versionId());
    }

    @Override
    public Map<Long, Long> countVersions(List<Long> resourceIds) {
        return resourceVersionRepository.countByResourceIds(resourceIds);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
