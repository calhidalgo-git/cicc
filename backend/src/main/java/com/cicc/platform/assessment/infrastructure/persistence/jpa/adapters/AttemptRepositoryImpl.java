package com.cicc.platform.assessment.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.assessment.domain.model.aggregates.Attempt;
import com.cicc.platform.assessment.domain.repositories.AttemptRepository;
import com.cicc.platform.assessment.infrastructure.persistence.jpa.assemblers.AssessmentPersistenceAssembler;
import com.cicc.platform.assessment.infrastructure.persistence.jpa.repositories.AttemptPersistenceRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class AttemptRepositoryImpl implements AttemptRepository {
    private final AttemptPersistenceRepository repository;

    public AttemptRepositoryImpl(AttemptPersistenceRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Attempt> findById(Long id) {
        return repository.findById(id).map(AssessmentPersistenceAssembler::toDomain);
    }

    @Override
    public Optional<Attempt> findOpenByUserIdAndAssessmentId(Long userId, Long assessmentId) {
        return repository.findFirstByUserIdAndAssessmentIdAndFinishedFalse(userId, assessmentId).map(AssessmentPersistenceAssembler::toDomain);
    }

    @Override
    public long countFinishedByUserIdAndAssessmentId(Long userId, Long assessmentId) {
        return repository.countByUserIdAndAssessmentIdAndFinishedTrue(userId, assessmentId);
    }

    @Override
    public List<Attempt> findByUserId(Long userId) {
        return repository.findByUserIdOrderByIdAsc(userId).stream().map(AssessmentPersistenceAssembler::toDomain).toList();
    }

    @Override
    public List<Attempt> findAllFinished() {
        return repository.findByFinishedTrueOrderByIdAsc().stream().map(AssessmentPersistenceAssembler::toDomain).toList();
    }

    @Override
    public List<Attempt> findOpenWithDeadlineBefore(Instant now) {
        return repository.findByFinishedFalseAndDeadlineLessThanEqual(now).stream().map(AssessmentPersistenceAssembler::toDomain).toList();
    }

    @Override
    public Attempt save(Attempt attempt) {
        return AssessmentPersistenceAssembler.toDomain(repository.saveAndFlush(AssessmentPersistenceAssembler.toPersistence(attempt)));
    }
}
