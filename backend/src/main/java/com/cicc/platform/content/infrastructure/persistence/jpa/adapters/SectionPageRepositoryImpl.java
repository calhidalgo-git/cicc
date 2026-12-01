package com.cicc.platform.content.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.content.domain.model.aggregates.SectionPage;
import com.cicc.platform.content.domain.repositories.SectionPageRepository;
import com.cicc.platform.content.infrastructure.persistence.jpa.assemblers.SectionPagePersistenceAssembler;
import com.cicc.platform.content.infrastructure.persistence.jpa.entities.SectionPagePersistenceEntity;
import com.cicc.platform.content.infrastructure.persistence.jpa.repositories.SectionPagePersistenceRepository;
import com.cicc.platform.shared.infrastructure.events.DomainEventPublisher;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public class SectionPageRepositoryImpl implements SectionPageRepository {
    private final SectionPagePersistenceRepository sectionPagePersistenceRepository;
    private final DomainEventPublisher domainEventPublisher;

    public SectionPageRepositoryImpl(SectionPagePersistenceRepository sectionPagePersistenceRepository,
                                     DomainEventPublisher domainEventPublisher) {
        this.sectionPagePersistenceRepository = sectionPagePersistenceRepository;
        this.domainEventPublisher = domainEventPublisher;
    }

    @Override
    public Optional<SectionPage> findBySlug(String slug) {
        return sectionPagePersistenceRepository.findBySlug(slug).map(SectionPagePersistenceAssembler::toDomainFromPersistence);
    }

    @Override
    public List<SectionPage> findAll() {
        return sectionPagePersistenceRepository.findAllByOrderByIdAsc().stream()
                .map(SectionPagePersistenceAssembler::toDomainFromPersistence)
                .toList();
    }

    @Override
    public boolean existsBySlug(String slug) {
        return sectionPagePersistenceRepository.existsBySlug(slug);
    }

    @Override
    @Transactional
    public SectionPage save(SectionPage page) {
        var entity = page.getId() == null
                ? new SectionPagePersistenceEntity()
                : sectionPagePersistenceRepository.findById(page.getId()).orElseGet(SectionPagePersistenceEntity::new);
        var saved = sectionPagePersistenceRepository.saveAndFlush(SectionPagePersistenceAssembler.toPersistenceFromDomain(page, entity));
        domainEventPublisher.publishAndClearEvents(page);
        return SectionPagePersistenceAssembler.toDomainFromPersistence(saved);
    }
}
