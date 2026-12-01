package com.cicc.platform.assessment.domain.repositories;

import com.cicc.platform.assessment.domain.model.aggregates.Attempt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AttemptRepository {
    Optional<Attempt> findById(Long id);

    Optional<Attempt> findOpenByUserIdAndAssessmentId(Long userId, Long assessmentId);

    long countFinishedByUserIdAndAssessmentId(Long userId, Long assessmentId);

    List<Attempt> findByUserId(Long userId);

    List<Attempt> findAllFinished();

    List<Attempt> findOpenWithDeadlineBefore(Instant now);

    /**
     * Saves the attempt. Throws DataIntegrityViolationException when it would be a second open
     * attempt of the same person and assessment.
     */
    Attempt save(Attempt attempt);
}
