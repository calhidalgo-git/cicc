package com.cicc.platform.library.infrastructure.persistence.jpa.assemblers;

import com.cicc.platform.library.domain.model.aggregates.Resource;
import com.cicc.platform.library.infrastructure.persistence.jpa.entities.ResourcePersistenceEntity;

public final class ResourcePersistenceAssembler {
    private ResourcePersistenceAssembler() {
    }

    public static Resource toDomainFromPersistence(ResourcePersistenceEntity entity) {
        if (entity == null) return null;
        return Resource.reconstitute(entity.getId(), entity.getTitle(), entity.getArea(), entity.getKind(),
                entity.getDescription(), entity.getUrl(), entity.isPublished(), entity.getLearningPathId());
    }

    public static ResourcePersistenceEntity toPersistenceFromDomain(Resource resource) {
        if (resource == null) return null;
        var entity = new ResourcePersistenceEntity();
        if (resource.getId() != null) {
            entity.setId(resource.getId());
        }
        entity.setTitle(resource.getTitle());
        entity.setArea(resource.getArea());
        entity.setKind(resource.getKind());
        entity.setDescription(resource.getDescription());
        entity.setUrl(resource.getUrl());
        entity.setPublished(resource.isPublished());
        entity.setLearningPathId(resource.getLearningPathId());
        return entity;
    }
}
