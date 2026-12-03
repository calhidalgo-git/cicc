package com.cicc.platform.library.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.library.domain.model.aggregates.ResourceVersion;
import com.cicc.platform.library.domain.repositories.ResourceVersionRepository;
import com.cicc.platform.library.infrastructure.persistence.jpa.assemblers.ResourceVersionPersistenceAssembler;
import com.cicc.platform.library.infrastructure.persistence.jpa.repositories.ResourceVersionPersistenceRepository;
import com.cicc.platform.shared.infrastructure.events.DomainEventPublisher;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class ResourceVersionRepositoryImpl implements ResourceVersionRepository {
    private final ResourceVersionPersistenceRepository resourceVersionPersistenceRepository;
    private final DomainEventPublisher domainEventPublisher;

    public ResourceVersionRepositoryImpl(ResourceVersionPersistenceRepository resourceVersionPersistenceRepository,
                                         DomainEventPublisher domainEventPublisher) {
        this.resourceVersionPersistenceRepository = resourceVersionPersistenceRepository;
        this.domainEventPublisher = domainEventPublisher;
    }

    @Override
    public Optional<ResourceVersion> findById(Long id) {
        return resourceVersionPersistenceRepository.findById(id).map(ResourceVersionPersistenceAssembler::toDomainFromPersistence);
    }

    @Override
    public List<ResourceVersion> findByResourceId(Long resourceId) {
        return resourceVersionPersistenceRepository.findByResourceIdOrderByNumberAsc(resourceId).stream()
                .map(ResourceVersionPersistenceAssembler::toDomainFromPersistence)
                .toList();
    }

    @Override
    public boolean existsByResourceIdAndNumber(Long resourceId, int number) {
        return resourceVersionPersistenceRepository.existsByResourceIdAndNumber(resourceId, number);
    }

    @Override
    public int findMaxNumberByResourceId(Long resourceId) {
        return resourceVersionPersistenceRepository.findMaxNumberByResourceId(resourceId);
    }

    @Override
    public Map<Long, Long> countByResourceIds(List<Long> resourceIds) {
        var counts = new HashMap<Long, Long>();
        if (resourceIds.isEmpty()) {
            return counts;
        }
        for (Object[] row : resourceVersionPersistenceRepository.countByResourceIds(resourceIds)) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }

    @Override
    public ResourceVersion save(ResourceVersion version) {
        var saved = resourceVersionPersistenceRepository.save(ResourceVersionPersistenceAssembler.toPersistenceFromDomain(version));
        domainEventPublisher.publishAndClearEvents(version);
        return ResourceVersionPersistenceAssembler.toDomainFromPersistence(saved);
    }
}
