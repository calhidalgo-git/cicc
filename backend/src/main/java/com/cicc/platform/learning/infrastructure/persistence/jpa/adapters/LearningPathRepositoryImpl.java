package com.cicc.platform.learning.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.valueobjects.Slug;
import com.cicc.platform.learning.domain.repositories.LearningPathRepository;
import com.cicc.platform.learning.infrastructure.persistence.jpa.assemblers.LearningPathPersistenceAssembler;
import com.cicc.platform.learning.infrastructure.persistence.jpa.repositories.LearningPathPersistenceRepository;
import com.cicc.platform.shared.infrastructure.events.DomainEventPublisher;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class LearningPathRepositoryImpl implements LearningPathRepository {
    private final LearningPathPersistenceRepository learningPathPersistenceRepository;
    private final DomainEventPublisher domainEventPublisher;

    public LearningPathRepositoryImpl(LearningPathPersistenceRepository learningPathPersistenceRepository,
                                      DomainEventPublisher domainEventPublisher) {
        this.learningPathPersistenceRepository = learningPathPersistenceRepository;
        this.domainEventPublisher = domainEventPublisher;
    }

    @Override
    public Optional<LearningPath> findById(Long id) {
        return learningPathPersistenceRepository.findById(id).map(LearningPathPersistenceAssembler::toDomainFromPersistence);
    }

    @Override
    public Optional<LearningPath> findBySlug(Slug slug) {
        return learningPathPersistenceRepository.findBySlug(slug.value()).map(LearningPathPersistenceAssembler::toDomainFromPersistence);
    }

    @Override
    public List<LearningPath> findAll() {
        return learningPathPersistenceRepository.findAllByOrderByPositionAscIdAsc().stream()
                .map(LearningPathPersistenceAssembler::toDomainFromPersistence)
                .toList();
    }

    @Override
    public boolean existsBySlug(Slug slug) {
        return learningPathPersistenceRepository.existsBySlug(slug.value());
    }

    @Override
    public boolean existsBySlugAndIdIsNot(Slug slug, Long id) {
        return learningPathPersistenceRepository.existsBySlugAndIdIsNot(slug.value(), id);
    }

    @Override
    public LearningPath save(LearningPath learningPath) {
        var saved = learningPathPersistenceRepository.save(LearningPathPersistenceAssembler.toPersistenceFromDomain(learningPath));
        domainEventPublisher.publishAndClearEvents(learningPath);
        return LearningPathPersistenceAssembler.toDomainFromPersistence(saved);
    }
}
