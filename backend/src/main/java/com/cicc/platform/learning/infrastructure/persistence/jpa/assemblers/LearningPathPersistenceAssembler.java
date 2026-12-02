package com.cicc.platform.learning.infrastructure.persistence.jpa.assemblers;

import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.valueobjects.Slug;
import com.cicc.platform.learning.infrastructure.persistence.jpa.entities.LearningPathPersistenceEntity;
import com.cicc.platform.shared.domain.model.valueobjects.SafeHtml;

public final class LearningPathPersistenceAssembler {
    private LearningPathPersistenceAssembler() {
    }

    public static LearningPath toDomainFromPersistence(LearningPathPersistenceEntity entity) {
        if (entity == null) return null;
        return LearningPath.reconstitute(
                entity.getId(),
                new Slug(entity.getSlug()),
                entity.getTitle(),
                entity.getArea(),
                entity.getDescription(),
                new SafeHtml(entity.getIntroHtml()),
                entity.getPosition(),
                entity.isOfficial(),
                entity.getTopic());
    }

    public static LearningPathPersistenceEntity toPersistenceFromDomain(LearningPath path) {
        if (path == null) return null;
        var entity = new LearningPathPersistenceEntity();
        if (path.getId() != null) {
            entity.setId(path.getId());
        }
        entity.setSlug(path.getSlug().value());
        entity.setTitle(path.getTitle());
        entity.setArea(path.getArea());
        entity.setDescription(path.getDescription());
        entity.setIntroHtml(path.getIntroHtml().html());
        entity.setPosition(path.getPosition());
        entity.setOfficial(path.isOfficial());
        entity.setTopic(path.getTopic());
        return entity;
    }
}
