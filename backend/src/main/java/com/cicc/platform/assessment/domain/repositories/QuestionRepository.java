package com.cicc.platform.assessment.domain.repositories;

import com.cicc.platform.assessment.domain.model.aggregates.Question;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface QuestionRepository {
    Optional<Question> findById(Long id);

    List<Question> findByAssessmentId(Long assessmentId);

    List<Question> findAll();

    Map<Long, Long> countByAssessment();

    Question save(Question question);
}
