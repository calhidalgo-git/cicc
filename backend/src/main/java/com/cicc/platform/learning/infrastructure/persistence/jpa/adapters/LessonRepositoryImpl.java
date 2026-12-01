package com.cicc.platform.learning.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;
import com.cicc.platform.learning.domain.repositories.LessonRepository;
import com.cicc.platform.learning.infrastructure.persistence.jpa.assemblers.LessonPersistenceAssembler;
import com.cicc.platform.learning.infrastructure.persistence.jpa.repositories.LessonPersistenceRepository;
import com.cicc.platform.shared.infrastructure.events.DomainEventPublisher;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class LessonRepositoryImpl implements LessonRepository {
    private final LessonPersistenceRepository lessonPersistenceRepository;
    private final DomainEventPublisher domainEventPublisher;

    public LessonRepositoryImpl(LessonPersistenceRepository lessonPersistenceRepository,
                                DomainEventPublisher domainEventPublisher) {
        this.lessonPersistenceRepository = lessonPersistenceRepository;
        this.domainEventPublisher = domainEventPublisher;
    }

    @Override
    public Optional<Lesson> findById(Long id) {
        return lessonPersistenceRepository.findById(id).map(LessonPersistenceAssembler::toDomainFromPersistence);
    }

    @Override
    public List<Lesson> findByLearningPathId(LearningPathId learningPathId) {
        return lessonPersistenceRepository.findByLearningPathIdOrderByPositionAsc(learningPathId.value()).stream()
                .map(LessonPersistenceAssembler::toDomainFromPersistence)
                .toList();
    }

    @Override
    public List<Lesson> findAll() {
        return lessonPersistenceRepository.findAll().stream()
                .map(LessonPersistenceAssembler::toDomainFromPersistence)
                .toList();
    }

    @Override
    public boolean existsByLearningPathIdAndPosition(LearningPathId learningPathId, int position) {
        return lessonPersistenceRepository.existsByLearningPathIdAndPosition(learningPathId.value(), position);
    }

    @Override
    public boolean existsByLearningPathIdAndPositionAndIdIsNot(LearningPathId learningPathId, int position, Long id) {
        return lessonPersistenceRepository.existsByLearningPathIdAndPositionAndIdIsNot(learningPathId.value(), position, id);
    }

    @Override
    public Lesson save(Lesson lesson) {
        var saved = lessonPersistenceRepository.save(LessonPersistenceAssembler.toPersistenceFromDomain(lesson));
        domainEventPublisher.publishAndClearEvents(lesson);
        return LessonPersistenceAssembler.toDomainFromPersistence(saved);
    }
}
