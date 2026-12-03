package com.cicc.platform.assessment.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.assessment.infrastructure.persistence.jpa.entities.AttemptPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttemptPersistenceRepository extends JpaRepository<AttemptPersistenceEntity, Long> {
    Optional<AttemptPersistenceEntity> findFirstByUserIdAndAssessmentIdAndFinishedFalse(Long userId, Long assessmentId);

    long countByUserIdAndAssessmentIdAndFinishedTrue(Long userId, Long assessmentId);

    List<AttemptPersistenceEntity> findByUserIdOrderByIdAsc(Long userId);

    List<AttemptPersistenceEntity> findByFinishedTrueOrderByIdAsc();

    List<AttemptPersistenceEntity> findByFinishedFalseAndDeadlineLessThanEqual(Instant now);
}
