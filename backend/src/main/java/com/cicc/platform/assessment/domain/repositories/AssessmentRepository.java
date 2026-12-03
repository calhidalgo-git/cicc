package com.cicc.platform.assessment.domain.repositories;

import com.cicc.platform.assessment.domain.model.aggregates.Assessment;

import java.util.List;
import java.util.Optional;

public interface AssessmentRepository {
    Optional<Assessment> findById(Long id);

    List<Assessment> findAll();

    Assessment save(Assessment assessment);
}
