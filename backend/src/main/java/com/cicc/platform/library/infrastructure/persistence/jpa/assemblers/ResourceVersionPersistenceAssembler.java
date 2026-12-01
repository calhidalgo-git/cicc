package com.cicc.platform.library.infrastructure.persistence.jpa.assemblers;

import com.cicc.platform.library.domain.model.aggregates.ResourceVersion;
import com.cicc.platform.library.infrastructure.persistence.jpa.entities.ResourceVersionPersistenceEntity;

public final class ResourceVersionPersistenceAssembler {
    private ResourceVersionPersistenceAssembler() {
    }

    public static ResourceVersion toDomainFromPersistence(ResourceVersionPersistenceEntity entity) {
        if (entity == null) return null;
        return ResourceVersion.reconstitute(entity.getId(), entity.getResourceId(), entity.getNumber(), entity.getNotes(),
                entity.getFilePath(), entity.getFileName(), entity.getContentType(), entity.getCreatedAt());
    }

    public static ResourceVersionPersistenceEntity toPersistenceFromDomain(ResourceVersion version) {
        if (version == null) return null;
        var entity = new ResourceVersionPersistenceEntity();
        if (version.getId() != null) {
            entity.setId(version.getId());
        }
        entity.setResourceId(version.getResourceId());
        entity.setNumber(version.getNumber());
        entity.setNotes(version.getNotes());
        entity.setFilePath(version.getFilePath());
        entity.setFileName(version.getFileName());
        entity.setContentType(version.getContentType());
        return entity;
    }
}
