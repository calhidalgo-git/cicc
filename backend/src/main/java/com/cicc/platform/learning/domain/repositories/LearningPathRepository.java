package com.cicc.platform.learning.domain.repositories;

import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.valueobjects.Slug;

import java.util.List;
import java.util.Optional;

/**
 * Learning path repository port.
 */
public interface LearningPathRepository {
    Optional<LearningPath> findById(Long id);

    Optional<LearningPath> findBySlug(Slug slug);

    /**
     * Every path ordered by position and id.
     */
    List<LearningPath> findAll();

    boolean existsBySlug(Slug slug);

    boolean existsBySlugAndIdIsNot(Slug slug, Long id);

    LearningPath save(LearningPath learningPath);
}
