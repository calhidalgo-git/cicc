package com.cicc.platform.learning.infrastructure.persistence.jpa.assemblers;

import com.cicc.platform.learning.domain.model.aggregates.Progress;
import com.cicc.platform.learning.domain.model.valueobjects.LessonId;
import com.cicc.platform.learning.domain.model.valueobjects.UserId;
import com.cicc.platform.learning.infrastructure.persistence.jpa.entities.ProgressPersistenceEntity;

public final class ProgressPersistenceAssembler {
    private ProgressPersistenceAssembler() {
    }

    public static Progress toDomainFromPersistence(ProgressPersistenceEntity entity) {
        if (entity == null) return null;
        return Progress.reconstitute(
                entity.getId(),
                new UserId(entity.getUserId()),
                new LessonId(entity.getLessonId()),
                entity.getCreatedAt());
    }

    public static ProgressPersistenceEntity toPersistenceFromDomain(Progress progress) {
        if (progress == null) return null;
        var entity = new ProgressPersistenceEntity();
        if (progress.getId() != null) {
            entity.setId(progress.getId());
        }
        entity.setUserId(progress.getUserId().value());
        entity.setLessonId(progress.getLessonId().value());
        return entity;
    }
}
