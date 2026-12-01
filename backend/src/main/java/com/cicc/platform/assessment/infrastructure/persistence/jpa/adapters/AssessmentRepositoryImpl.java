package com.cicc.platform.assessment.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.repositories.AssessmentRepository;
import com.cicc.platform.assessment.infrastructure.persistence.jpa.assemblers.AssessmentPersistenceAssembler;
import com.cicc.platform.assessment.infrastructure.persistence.jpa.repositories.AssessmentPersistenceRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class AssessmentRepositoryImpl implements AssessmentRepository {
    private final AssessmentPersistenceRepository repository;

    public AssessmentRepositoryImpl(AssessmentPersistenceRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Assessment> findById(Long id) {
        return repository.findById(id).map(AssessmentPersistenceAssembler::toDomain);
    }

    @Override
    public List<Assessment> findAll() {
        return repository.findAllByOrderByIdAsc().stream().map(AssessmentPersistenceAssembler::toDomain).toList();
    }

    @Override
    public Assessment save(Assessment assessment) {
        return AssessmentPersistenceAssembler.toDomain(repository.save(AssessmentPersistenceAssembler.toPersistence(assessment)));
    }
}
