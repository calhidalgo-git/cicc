package com.cicc.platform.library.interfaces.rest.transform;

import com.cicc.platform.learning.interfaces.acl.LearningContextFacade.LearningPathSummary;
import com.cicc.platform.library.domain.model.aggregates.Resource;
import com.cicc.platform.library.domain.model.aggregates.ResourceVersion;
import com.cicc.platform.library.interfaces.rest.resources.ResourceResource;
import com.cicc.platform.library.interfaces.rest.resources.ResourceVersionResource;

import java.util.Optional;

public class ResourceResourceFromEntityAssembler {
    public static ResourceResource toResourceFromEntity(Resource resource, Optional<LearningPathSummary> path, long versionCount) {
        return new ResourceResource(
                resource.getId(),
                resource.getTitle(),
                path.map(LearningPathSummary::title).orElse(resource.getTitle()),
                resource.getArea().label(),
                resource.getKind(),
                resource.getDisplayKind(),
                resource.getDescription(),
                resource.getUrl(),
                resource.isPublished(),
                resource.getLearningPathId(),
                path.map(LearningPathSummary::slug).orElse(null),
                versionCount);
    }

    public static ResourceVersionResource toResourceFromEntity(ResourceVersion version) {
        return new ResourceVersionResource(version.getId(), version.getNumber(), version.getNotes(), version.hasFile(),
                version.getFileName(), version.getCreatedAt());
    }
}
