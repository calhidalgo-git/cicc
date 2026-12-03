package com.cicc.platform.library.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.library.domain.model.aggregates.Resource;
import com.cicc.platform.library.domain.repositories.ResourceRepository;
import com.cicc.platform.library.infrastructure.persistence.jpa.assemblers.ResourcePersistenceAssembler;
import com.cicc.platform.library.infrastructure.persistence.jpa.repositories.ResourcePersistenceRepository;
import com.cicc.platform.shared.infrastructure.events.DomainEventPublisher;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ResourceRepositoryImpl implements ResourceRepository {
    private final ResourcePersistenceRepository resourcePersistenceRepository;
    private final DomainEventPublisher domainEventPublisher;

    public ResourceRepositoryImpl(ResourcePersistenceRepository resourcePersistenceRepository, DomainEventPublisher domainEventPublisher) {
        this.resourcePersistenceRepository = resourcePersistenceRepository;
        this.domainEventPublisher = domainEventPublisher;
    }

    @Override
    public Optional<Resource> findById(Long id) {
        return resourcePersistenceRepository.findById(id).map(ResourcePersistenceAssembler::toDomainFromPersistence);
    }

    @Override
    public List<Resource> search(String text, String area, String kind, boolean includeUnpublished) {
        return resourcePersistenceRepository.search(text, area, kind, includeUnpublished).stream()
                .map(ResourcePersistenceAssembler::toDomainFromPersistence)
                .toList();
    }

    @Override
    public Resource save(Resource resource) {
        var saved = resourcePersistenceRepository.save(ResourcePersistenceAssembler.toPersistenceFromDomain(resource));
        domainEventPublisher.publishAndClearEvents(resource);
        return ResourcePersistenceAssembler.toDomainFromPersistence(saved);
    }
}
