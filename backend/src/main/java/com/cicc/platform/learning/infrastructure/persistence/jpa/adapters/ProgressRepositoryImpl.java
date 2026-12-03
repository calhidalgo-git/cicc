package com.cicc.platform.learning.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.learning.domain.model.aggregates.Progress;
import com.cicc.platform.learning.domain.model.valueobjects.LessonId;
import com.cicc.platform.learning.domain.model.valueobjects.UserId;
import com.cicc.platform.learning.domain.repositories.ProgressRepository;
import com.cicc.platform.learning.infrastructure.persistence.jpa.assemblers.ProgressPersistenceAssembler;
import com.cicc.platform.learning.infrastructure.persistence.jpa.repositories.ProgressPersistenceRepository;
import com.cicc.platform.shared.infrastructure.events.DomainEventPublisher;
import org.springframework.stereotype.Repository;

import java.util.HashSet;
import java.util.Set;

@Repository
public class ProgressRepositoryImpl implements ProgressRepository {
    private final ProgressPersistenceRepository progressPersistenceRepository;
    private final DomainEventPublisher domainEventPublisher;

    public ProgressRepositoryImpl(ProgressPersistenceRepository progressPersistenceRepository,
                                  DomainEventPublisher domainEventPublisher) {
        this.progressPersistenceRepository = progressPersistenceRepository;
        this.domainEventPublisher = domainEventPublisher;
    }

    @Override
    public boolean existsByUserIdAndLessonId(UserId userId, LessonId lessonId) {
        return progressPersistenceRepository.existsByUserIdAndLessonId(userId.value(), lessonId.value());
    }

    @Override
    public Set<Long> findCompletedLessonIdsByUserId(UserId userId) {
        return new HashSet<>(progressPersistenceRepository.findLessonIdsByUserId(userId.value()));
    }

    @Override
    public Progress save(Progress progress) {
        var saved = progressPersistenceRepository.save(ProgressPersistenceAssembler.toPersistenceFromDomain(progress));
        domainEventPublisher.publishAndClearEvents(progress);
        return ProgressPersistenceAssembler.toDomainFromPersistence(saved);
    }
}
