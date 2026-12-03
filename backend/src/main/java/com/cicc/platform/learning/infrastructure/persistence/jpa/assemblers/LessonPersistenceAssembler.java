package com.cicc.platform.learning.infrastructure.persistence.jpa.assemblers;

import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;
import com.cicc.platform.learning.infrastructure.persistence.jpa.entities.LessonPersistenceEntity;
import com.cicc.platform.shared.domain.model.valueobjects.SafeHtml;

public final class LessonPersistenceAssembler {
    private LessonPersistenceAssembler() {
    }

    public static Lesson toDomainFromPersistence(LessonPersistenceEntity entity) {
        if (entity == null) return null;
        return Lesson.reconstitute(
                entity.getId(),
                new LearningPathId(entity.getLearningPathId()),
                entity.getTitle(),
                new SafeHtml(entity.getBodyHtml()),
                entity.getBody(),
                entity.getPosition(),
                entity.getOfficialKey());
    }

    public static LessonPersistenceEntity toPersistenceFromDomain(Lesson lesson) {
        if (lesson == null) return null;
        var entity = new LessonPersistenceEntity();
        if (lesson.getId() != null) {
            entity.setId(lesson.getId());
        }
        entity.setLearningPathId(lesson.getLearningPathId().value());
        entity.setTitle(lesson.getTitle());
        entity.setBodyHtml(lesson.getBodyHtml().html());
        entity.setBody(lesson.getBody());
        entity.setPosition(lesson.getPosition());
        entity.setOfficialKey(lesson.getOfficialKey());
        return entity;
    }
}
